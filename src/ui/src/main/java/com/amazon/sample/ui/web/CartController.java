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

import com.amazon.sample.ui.services.carts.CartsService;
import com.amazon.sample.ui.web.payload.CartChangeRequest;
import com.amazon.sample.ui.web.util.RequiresCommonAttributes;
import com.amazon.sample.ui.web.util.SessionIDUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/cart")
@Slf4j
@RequiresCommonAttributes
public class CartController {

  private static final int MIN_QUANTITY = 1;
  private static final int MAX_QUANTITY = 10;

  private final CartsService cartsService;

  public CartController(@Autowired CartsService cartsService) {
    this.cartsService = cartsService;
  }

  @GetMapping
  public String cart(ServerHttpRequest request, Model model) {
    String sessionId = SessionIDUtil.getSessionId(request);

    model.addAttribute("fullCart", cartsService.getCart(sessionId));

    return "cart";
  }

  @PostMapping
  public Mono<ResponseEntity<Void>> add(
    @ModelAttribute CartChangeRequest addRequest,
    ServerHttpRequest request
  ) {
    String sessionId = SessionIDUtil.getSessionId(request);

    return this.cartsService.addItem(
        sessionId,
        addRequest.getProductId(),
        addRequest.getQuantity()
      ).thenReturn(redirectOrNoContent(request));
  }

  @PostMapping("/remove")
  public Mono<ResponseEntity<Void>> remove(
    @ModelAttribute CartChangeRequest addRequest,
    ServerHttpRequest request
  ) {
    String sessionId = SessionIDUtil.getSessionId(request);

    return this.cartsService.removeItem(
        sessionId,
        addRequest.getProductId()
      ).thenReturn(redirectOrNoContent(request));
  }

  @PostMapping("/update")
  public Mono<ResponseEntity<Void>> update(
    @ModelAttribute CartChangeRequest updateRequest,
    ServerHttpRequest request
  ) {
    if (
      updateRequest.getProductId() == null ||
      updateRequest.getQuantity() < MIN_QUANTITY ||
      updateRequest.getQuantity() > MAX_QUANTITY
    ) {
      throw new ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "quantity must be between 1 and 10"
      );
    }

    String sessionId = SessionIDUtil.getSessionId(request);

    return this.cartsService.updateItem(
        sessionId,
        updateRequest.getProductId(),
        updateRequest.getQuantity()
      ).thenReturn(redirectOrNoContent(request));
  }

  // Script-driven calls (Accept: application/json) refresh the page in place,
  // plain form posts keep the redirect.
  private ResponseEntity<Void> redirectOrNoContent(ServerHttpRequest request) {
    return request.getHeaders().getAccept().contains(MediaType.APPLICATION_JSON)
      ? ResponseEntity.noContent().build()
      : ResponseEntity.status(HttpStatus.SEE_OTHER)
        .location(java.net.URI.create("/cart"))
        .build();
  }
}
