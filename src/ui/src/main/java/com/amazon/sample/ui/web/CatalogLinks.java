package com.amazon.sample.ui.web;

import org.springframework.web.util.UriComponentsBuilder;

/**
 * Builds /catalog URLs that carry the active filters, leaving blank ones out.
 * Used by catalog.html for category, paginator and clear-filter links.
 */
public record CatalogLinks(
  String tag,
  String keyword,
  String order,
  String price
) {
  public String page(int page) {
    return build(tag, true, page);
  }

  public String forTag(String otherTag) {
    return build(otherTag, true, null);
  }

  /** Drops keyword, sort and price but keeps the category. */
  public String clear() {
    return build(tag, false, null);
  }

  /** Drops one filter ("tag", "keyword", "order" or "price") and keeps the rest. */
  public String without(String name) {
    CatalogLinks rest = new CatalogLinks(
      name.equals("tag") ? "" : tag,
      name.equals("keyword") ? "" : keyword,
      name.equals("order") ? "" : order,
      name.equals("price") ? "" : price
    );
    return rest.build(rest.tag, true, null);
  }

  private String build(String tagValue, boolean withFilters, Integer page) {
    UriComponentsBuilder b = UriComponentsBuilder.fromPath("/catalog");
    add(b, "tag", tagValue);
    if (withFilters) {
      add(b, "keyword", keyword);
      add(b, "order", order);
      add(b, "price", price);
    }
    if (page != null) {
      b.queryParam("page", page);
    }
    return b.build().encode().toUriString();
  }

  private static void add(UriComponentsBuilder b, String name, String value) {
    if (value != null && !value.isEmpty()) {
      b.queryParam(name, value);
    }
  }
}
