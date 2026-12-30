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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.amazon.sample.ui.services.carts.CartsService;
import java.time.Duration;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@AutoConfigureWebTestClient
class CartUnavailableTests {

  private static final String[] PAGES = {
    "/",
    "/catalog",
    "/catalog/d4edfedb-dbe9-4dd9-aae8-009489394955",
  };

  @Autowired
  private WebTestClient client;

  @MockitoBean
  private CartsService cartsService;

  @Test
  void pagesLoadWithoutCartBarWhenCartsFails() {
    // like the HTTP client, this throws from the call itself
    when(cartsService.getCart(anyString())).thenThrow(
      new IllegalStateException("carts down")
    );

    assertPagesLoadWithoutCartBar();
  }

  @Test
  void pagesDoNotWaitForHungCarts() {
    // like a socket read: blocks past the test client's 5s response timeout
    // and ignores the interrupt sent on cancel
    when(cartsService.getCart(anyString())).thenAnswer(i -> {
      long end = System.nanoTime() + Duration.ofSeconds(8).toNanos();
      while (System.nanoTime() < end) {
        LockSupport.parkNanos(10_000_000);
        Thread.interrupted();
      }
      return null;
    });

    assertPagesLoadWithoutCartBar();
  }

  private void assertPagesLoadWithoutCartBar() {
    for (String path : PAGES) {
      String html = client
        .get()
        .uri(path)
        .accept(MediaType.TEXT_HTML)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .returnResult()
        .getResponseBody();

      assertThat(html).as(path).doesNotContain("id=\"cart-bar\"");
    }
  }
}
