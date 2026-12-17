import Checkout from "./Checkout";

class CheckoutOrder extends Checkout {
  constructor() {
    super();
  }

  email() {
    return cy.get("#order-email");
  }

  items() {
    return cy.get("#order-items");
  }

  address() {
    return cy.get("#order-address");
  }

  delivery() {
    return cy.get("#order-delivery");
  }

  copyButton() {
    return cy.get("#copy-order-id");
  }

  continueShopping() {
    return cy.get("#continue-shopping");
  }

  tax() {
    return cy.get("#order-tax");
  }

  shipping() {
    return cy.get("#order-shipping");
  }

  subtotal() {
    return cy.get("#order-subtotal");
  }

  total() {
    return cy.get("#order-total");
  }
}

module.exports = CheckoutOrder;
