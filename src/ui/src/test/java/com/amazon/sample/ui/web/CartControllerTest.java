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

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazon.sample.ui.services.carts.CartsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class CartControllerTest {

  private CartsService carts;
  private WebTestClient client;

  @BeforeEach
  void setUp() {
    carts = mock(CartsService.class);
    when(carts.updateItem(anyString(), anyString(), anyInt())).thenReturn(
      Mono.empty()
    );
    client = WebTestClient.bindToController(new CartController(carts))
      .build();
  }

  private WebTestClient.ResponseSpec update(String quantity, boolean json) {
    var req = client
      .post()
      .uri("/cart/update")
      .header("X-Session-ID", "s1")
      .contentType(MediaType.APPLICATION_FORM_URLENCODED)
      .body(
        org.springframework.web.reactive.function.BodyInserters.fromFormData(
          "productId",
          "p1"
        ).with("quantity", quantity)
      );
    if (json) req = req.accept(MediaType.APPLICATION_JSON);
    return req.exchange();
  }

  @Test
  void validQuantityIsStoredAndRedirects() {
    update("7", false)
      .expectStatus()
      .isSeeOther()
      .expectHeader()
      .valueEquals("Location", "/cart");
    verify(carts).updateItem("s1", "p1", 7);
  }

  @Test
  void jsonCallerGetsNoContent() {
    update("10", true).expectStatus().isNoContent();
    verify(carts).updateItem("s1", "p1", 10);
  }

  @Test
  void invalidQuantityIsRejectedAndCartUnchanged() {
    for (String q : new String[] { "0", "11", "-1", "abc" }) {
      update(q, true).expectStatus().isBadRequest();
    }
    verify(carts, never()).updateItem(anyString(), anyString(), anyInt());
  }
}
