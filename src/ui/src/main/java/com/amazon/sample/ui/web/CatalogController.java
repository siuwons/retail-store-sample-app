/*
 * Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
 * SPDX-License-Identifier: MIT-0
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this
 * software and associated documentation files (the "Software"), to deal in the Software
 * without restriction, including without limitation the rights to use, copy, modify,
 * merge, publish, distribute, sublicense, and/or sell copies of the Software, and to
 * permit persons to whom the Software is furnished to do so.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
 * PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
 * HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION
 * OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE
 * SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.amazon.sample.ui.web;

import com.amazon.sample.ui.services.catalog.CatalogService;
import com.amazon.sample.ui.services.recommendations.RecommendationsService;
import com.amazon.sample.ui.web.util.RequiresCommonAttributes;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/catalog")
@Slf4j
@RequiresCommonAttributes
public class CatalogController {

  private static final Integer RECOMMENDATIONS_SIZE = 3;
  private static final int MAX_KEYWORD_LENGTH = 100;
  private static final int MAX_PAGE_SIZE = 48;
  private static final Set<String> SORT_ORDERS = Set.of(
    "name",
    "price_asc",
    "price_desc"
  );

  /** Inclusive bounds; prices are whole dollars. Keys are the `price` URL values. */
  private record PriceRange(Integer min, Integer max) {}

  private static final Map<String, PriceRange> PRICE_RANGES = Map.of(
    "under-100", new PriceRange(null, 99),
    "under-1000", new PriceRange(null, 999),
    "1000-plus", new PriceRange(1000, null)
  );

  private CatalogService catalogService;
  private RecommendationsService recommendationsService;

  public CatalogController(
    @Autowired CatalogService catalogService,
    @Autowired RecommendationsService recommendationsService
  ) {
    this.catalogService = catalogService;
    this.recommendationsService = recommendationsService;
  }

  @GetMapping("")
  public Mono<String> catalog(
    @RequestParam(required = false, defaultValue = "") String tag,
    @RequestParam(required = false, defaultValue = "") String keyword,
    @RequestParam(required = false, defaultValue = "") String order,
    @RequestParam(required = false, defaultValue = "") String price,
    @RequestParam(required = false, defaultValue = "1") int page,
    @RequestParam(required = false, defaultValue = "6") int size,
    ServerHttpRequest request,
    Model model
  ) {
    String q = keyword.strip();
    if (q.length() > MAX_KEYWORD_LENGTH) {
      q = q.substring(0, MAX_KEYWORD_LENGTH);
    }
    String sort = SORT_ORDERS.contains(order) ? order : "";
    PriceRange range = PRICE_RANGES.get(price);
    String priceKey = range == null ? "" : price;
    int pageNumber = Math.max(page, 1);
    int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    String keywordFinal = q;

    model.addAttribute("tags", this.catalogService.getTags());
    model.addAttribute("selectedTag", tag);
    model.addAttribute("searchError", false);
    model.addAttribute("keyword", q);
    model.addAttribute("order", sort);
    model.addAttribute("price", priceKey);
    model.addAttribute("links", new CatalogLinks(tag, q, sort, priceKey));
    model.addAttribute(
      "filtersActive",
      !q.isEmpty() || !sort.isEmpty() || !priceKey.isEmpty()
    );

    Integer min = range == null ? null : range.min();
    Integer max = range == null ? null : range.max();

    return Mono.defer(() ->
      catalogService.getProducts(tag, keywordFinal, sort, min, max, pageNumber, pageSize)
    )
      .onErrorResume(e -> {
        // Keep the shop usable when filtering fails: show the unfiltered list.
        log.warn("Catalog filter request failed, falling back to unfiltered list", e);
        model.addAttribute("searchError", true);
        return Mono.defer(() ->
          catalogService.getProducts(tag, "", "", null, null, 1, pageSize)
        );
      })
      .map(result -> {
        model.addAttribute("catalog", result);
        return "catalog";
      });
  }

  @GetMapping("/{id}")
  public String item(
    @PathVariable String id,
    ServerHttpRequest request,
    Model model
  ) {
    model.addAttribute("item", catalogService.getProduct(id));
    model.addAttribute(
      "recommendations",
      recommendationsService.getRecommendations(id, RECOMMENDATIONS_SIZE)
    );

    return "detail";
  }

  @GetMapping("/search")
  public String catalogSearch(
    @RequestParam(required = false, defaultValue = "") String keyword
  ) {
    // Legacy URL: search is now part of /catalog so it composes with the other filters.
    if (keyword.isBlank()) {
      return "redirect:/catalog";
    }
    return (
      "redirect:" +
      UriComponentsBuilder.fromPath("/catalog")
        .queryParam("keyword", "{k}")
        .encode()
        .buildAndExpand(keyword)
        .toUriString()
    );
  }
}
