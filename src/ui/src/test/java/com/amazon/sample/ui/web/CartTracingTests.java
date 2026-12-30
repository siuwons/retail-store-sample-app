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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.amazon.sample.ui.services.carts.CartsService;
import com.amazon.sample.ui.services.carts.model.Cart;
import com.amazon.sample.ui.web.util.CommonAttributesControllerAdvice;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.ContextKey;
import io.opentelemetry.context.Scope;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.ui.ConcurrentModel;
import reactor.core.publisher.Mono;

class CartTracingTests {

  private static final ContextKey<String> KEY = ContextKey.named("test");

  @Test
  void cartCallKeepsTheRequestTraceContext() {
    AtomicReference<String> seen = new AtomicReference<>();
    CartsService carts = mock(CartsService.class);
    when(carts.getCart(any())).thenAnswer(i -> {
      seen.set(Context.current().get(KEY));
      return Mono.just(new Cart(new ArrayList<>()));
    });

    try (Scope scope = Context.current().with(KEY, "request").makeCurrent()) {
      new CommonAttributesControllerAdvice(carts)
        .populateCommon(
          MockServerHttpRequest.get("/").build(),
          new ConcurrentModel()
        )
        .block();
    }

    assertThat(seen.get()).isEqualTo("request");
  }
}
