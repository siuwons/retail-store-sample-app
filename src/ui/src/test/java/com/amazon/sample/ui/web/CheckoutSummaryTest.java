package com.amazon.sample.ui.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.amazon.sample.ui.services.checkout.CheckoutService;
import com.amazon.sample.ui.services.checkout.model.Checkout;
import com.amazon.sample.ui.services.checkout.model.CheckoutItem;
import com.amazon.sample.ui.services.checkout.model.ShippingOption;
import com.amazon.sample.ui.web.payload.CheckoutDeliveryMethodRequest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.ui.ConcurrentModel;

class CheckoutSummaryTest {

  private static final List<ShippingOption> OPTIONS = List.of(
    new ShippingOption("Priority", 10, "priority", 10),
    new ShippingOption("Express", 25, "express", 5)
  );

  private ConcurrentModel delivery(Checkout checkout, String token) {
    var model = new ConcurrentModel();
    new CheckoutController(mock(CheckoutService.class)).showDelivery(
      checkout,
      new CheckoutDeliveryMethodRequest(token),
      MockServerHttpRequest.get("/checkout").build(),
      model
    );
    return model;
  }

  @Test
  void estimateSkipsWeekends() {
    var estimate = CheckoutController.estimateDelivery(
      LocalDate.of(2026, 12, 30),
      5
    );

    assertEquals("Jan 6", estimate.from());
    assertEquals("Jan 8", estimate.to());
  }

  @Test
  void deliveryTotalAddsSelectedOptionOnce() {
    // the stored checkout already includes $10 shipping
    var checkout = new Checkout(List.of(), 560, 5, 10, 575, OPTIONS);

    var model = delivery(checkout, "express");

    assertEquals(25, model.getAttribute("summaryShipping"));
    assertEquals(590, model.getAttribute("summaryTotal"));
  }

  @Test
  void deliveryTotalWithoutSelectionHasNoShipping() {
    var checkout = new Checkout(List.of(), 560, 5, -1, 565, OPTIONS);

    var model = delivery(checkout, null);

    assertEquals(0, model.getAttribute("summaryShipping"));
    assertEquals(565, model.getAttribute("summaryTotal"));
  }

  @Test
  void itemCountIsTotalQuantity() {
    var first = new CheckoutItem();
    first.setQuantity(2);
    var second = new CheckoutItem();
    second.setQuantity(3);

    var checkout = new Checkout(List.of(first, second), 0, 0, 0, 0, OPTIONS);

    assertEquals(5, checkout.getItemCount());
  }
}
