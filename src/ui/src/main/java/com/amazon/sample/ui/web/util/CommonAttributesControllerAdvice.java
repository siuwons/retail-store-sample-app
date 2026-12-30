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

package com.amazon.sample.ui.web.util;

import com.amazon.sample.ui.services.carts.CartsService;
import com.amazon.sample.ui.services.carts.model.Cart;
import io.opentelemetry.context.Context;
import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import reactor.core.publisher.Mono;

@Slf4j
@ControllerAdvice(annotations = RequiresCommonAttributes.class)
public class CommonAttributesControllerAdvice {

  private static final Duration CART_TIMEOUT = Duration.ofSeconds(2);

  private final CartsService cartsService;

  // taskWrapping carries the trace context over to the call's thread.
  // An abandoned call lives until the HTTP client gives up (10s).
  private final Executor cartCalls = Context.taskWrapping(
    Executors.newVirtualThreadPerTaskExecutor()
  );

  @Value("${retail.ui.disable-demo-warnings}")
  private boolean disableDemoWarnings;

  public CommonAttributesControllerAdvice(CartsService cartsService) {
    this.cartsService = cartsService;
  }

  // returning the Mono makes WebFlux wait for the cart before the handler runs
  @ModelAttribute
  public Mono<Void> populateCommon(ServerHttpRequest request, Model model) {
    model.addAttribute("disableDemoWarnings", disableDemoWarnings);
    return populateCart(request, model);
  }

  private Mono<Void> populateCart(ServerHttpRequest request, Model model) {
    String sessionId = SessionIDUtil.getSessionId(request);

    // The carts client blocks and ignores cancellation, so it runs on its own
    // threads. On a Reactor scheduler a timed-out call keeps its thread while
    // the scheduler hands that thread to the next task (session lookup included).
    return Mono.fromFuture(
      () ->
        CompletableFuture.supplyAsync(
          () -> cartsService.getCart(sessionId).block(),
          cartCalls
        ),
      true
    )
      .timeout(CART_TIMEOUT)
      .onErrorResume(e -> {
        log.warn("Cart unavailable: {}", e.toString());
        return Mono.just(new Cart(new ArrayList<>()));
      })
      .doOnNext(cart -> model.addAttribute("cart", cart))
      .then();
  }
}
