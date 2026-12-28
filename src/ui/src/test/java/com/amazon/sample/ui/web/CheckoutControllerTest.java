package com.amazon.sample.ui.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.amazon.sample.ui.client.checkout.CheckoutClient;
import com.amazon.sample.ui.services.carts.CartsService;
import com.amazon.sample.ui.services.carts.model.Cart;
import com.amazon.sample.ui.services.checkout.KiotaCheckoutService;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.ui.ConcurrentModel;
import reactor.core.publisher.Mono;

class CheckoutControllerTest {

  @Test
  void emptyCartRedirectsToCartWithoutCallingCheckout() {
    CartsService carts = mock(CartsService.class);
    CheckoutClient client = mock(CheckoutClient.class);
    when(carts.getCart("s1")).thenReturn(Mono.just(new Cart(new ArrayList<>())));
    CheckoutController controller = new CheckoutController(
      new KiotaCheckoutService(client, null, carts)
    );

    String view = controller
      .checkout(
        MockServerHttpRequest.get("/checkout")
          .header("X-Session-ID", "s1")
          .build(),
        new ConcurrentModel()
      )
      .block();

    assertEquals("redirect:/cart", view);
    verifyNoInteractions(client);
  }
}
