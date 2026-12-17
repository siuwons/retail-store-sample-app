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

package com.amazon.sample.ui.services.catalog;

import com.amazon.sample.ui.services.catalog.model.Product;
import com.amazon.sample.ui.services.catalog.model.ProductPage;
import com.amazon.sample.ui.services.catalog.model.ProductTag;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.Data;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class MockCatalogService implements CatalogService {

  private Map<String, Product> products;
  private Map<String, ProductTag> tags;

  public MockCatalogService() {
    tags = loadTagsFromJson();
    products = loadProductsFromJson();
  }

  private Map<String, ProductTag> loadTagsFromJson() {
    Map<String, ProductTag> tagMap = new HashMap<>();

    try {
      // Load the JSON file from classpath
      InputStream inputStream = getClass().getResourceAsStream(
        "/data/tags.json"
      );
      if (inputStream == null) {
        throw new RuntimeException("Could not find tags.json in classpath");
      }

      // Read the JSON content
      ObjectMapper mapper = new ObjectMapper();
      List<TagData> tagList = mapper.readValue(
        inputStream,
        mapper
          .getTypeFactory()
          .constructCollectionType(List.class, TagData.class)
      );

      // Convert to ProductTag objects and populate the map
      for (TagData tag : tagList) {
        tagMap.put(
          tag.getName(),
          new ProductTag(tag.getName(), tag.getDisplayName())
        );
      }
    } catch (IOException e) {
      throw new RuntimeException("Failed to load tags from JSON file", e);
    }

    return tagMap;
  }

  private Map<String, Product> loadProductsFromJson() {
    Map<String, Product> productMap = new HashMap<>();

    try {
      // Load the JSON file from classpath
      InputStream inputStream = getClass().getResourceAsStream(
        "/data/products.json"
      );
      if (inputStream == null) {
        throw new RuntimeException("Could not find products.json in classpath");
      }

      // Read the JSON content
      ObjectMapper mapper = new ObjectMapper();
      List<ProductData> productList = mapper.readValue(
        inputStream,
        mapper
          .getTypeFactory()
          .constructCollectionType(List.class, ProductData.class)
      );

      // Convert to Product objects and populate the map
      for (ProductData productData : productList) {
        // Convert tags from strings to ProductTag objects
        List<ProductTag> productTags = productData
          .getTags()
          .stream()
          .map(tagName -> tags.get(tagName))
          .filter(Objects::nonNull)
          .collect(Collectors.toList());

        Product product = new Product(
          productData.getId(),
          productData.getName(),
          productData.getDescription(),
          productData.getPrice(),
          productTags
        );

        productMap.put(product.getId(), product);
      }
    } catch (IOException e) {
      throw new RuntimeException("Failed to load products from JSON file", e);
    }

    return productMap;
  }

  @Data
  private static class TagData {

    private String name;
    private String displayName;
  }

  @Data
  private static class ProductData {

    private String id;
    private String name;
    private String description;
    private int price;
    private List<String> tags;
  }

  @Override
  public Mono<ProductPage> getProducts(
    String tag,
    String keyword,
    String order,
    Integer minPrice,
    Integer maxPrice,
    int page,
    int size
  ) {
    String kw = keyword == null ? "" : keyword.trim().toLowerCase();

    Comparator<Product> byName = Comparator.comparing(Product::getName);
    Comparator<Product> comparator = switch (order == null ? "" : order) {
      case "price_asc" -> Comparator.comparingInt(Product::getPrice).thenComparing(byName);
      case "price_desc" -> Comparator.comparingInt(Product::getPrice).reversed().thenComparing(byName);
      default -> byName;
    };

    List<Product> productList = this.products.values()
      .stream()
      .filter(product -> tag == null || tag.isBlank() || product.hasTag(tag))
      .filter(product -> kw.isEmpty() ||
        product.getName().toLowerCase().contains(kw) ||
        product.getDescription().toLowerCase().contains(kw))
      .filter(product -> minPrice == null || product.getPrice() >= minPrice)
      .filter(product -> maxPrice == null || product.getPrice() <= maxPrice)
      .sorted(comparator)
      .collect(Collectors.toList());

    int start = Math.min(Math.max(page - 1, 0) * size, productList.size());
    int end = Math.min(start + size, productList.size());

    return Mono.just(
      new ProductPage(page, size, productList.size(), productList.subList(start, end))
    );
  }

  @Override
  public Mono<Product> getProduct(String productId) {
    return Mono.just(this.products.get(productId));
  }

  @Override
  public Flux<ProductTag> getTags() {
    return Flux.fromIterable(this.tags.values());
  }
}
