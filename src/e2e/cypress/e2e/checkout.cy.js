import CheckoutAddress from "../pages/CheckoutAddress";
import CheckoutOrder from "../pages/CheckoutOrder";
import Cart from "../pages/Cart";
import Product from "../pages/Product";

const cart = new Cart();
const checkout = new CheckoutAddress();
const checkoutOrder = new CheckoutOrder();
const product1 = new Product("d27cf49f-b689-4a75-a249-d373e0330bb5");
const product2 = new Product("4f18544b-70a5-4352-8e19-0d070f46745d");

describe("testing checkout", () => {
  describe("single product", () => {
    beforeEach(() => {
      product1.visit();
      product1.addToCart().click();
      cart.checkout().click();
    });

    it("should visit checkout", () => {
      checkout.visit();
    });

    it("should process order", () => {
      checkout.visit();

      new CheckoutAddress().submit();

      new CheckoutAddress().submit();

      new CheckoutAddress().submit();

      checkoutOrder.shipping().should("contain.text", "$10");
      checkoutOrder.tax().should("contain.text", "$5");
      checkoutOrder.items().should("contain.text", "Quantity: 1");
      checkoutOrder.items().should("contain.text", "$150");
      checkoutOrder.address().should("contain.text", "100 Main Street");
      checkoutOrder.address().should("contain.text", "Anytown, CA 11111");
      checkoutOrder.delivery().should("contain.text", "Estimated delivery");
      checkoutOrder.email().should("contain.text", "john_doe@example.com");
      checkoutOrder.continueShopping().should("have.attr", "href", "/catalog");
      checkoutOrder.subtotal().should("contain.text", "$150");
      checkoutOrder.total().should("contain.text", "$165");
    });
  });

  describe("multiple products", () => {
    beforeEach(() => {
      product1.visit();
      product1.addToCart().click();
      product2.visit();
      product2.addToCart().click();
      cart.checkout().click();
    });

    it("should visit checkout", () => {
      checkout.visit();
    });

    it("should process order", () => {
      checkout.visit();

      new CheckoutAddress().submit();

      new CheckoutAddress().submit();

      new CheckoutAddress().submit();

      checkoutOrder.shipping().should("contain.text", "$10");
      checkoutOrder.tax().should("contain.text", "$5");
      checkoutOrder.subtotal().should("contain.text", "$360");
      checkoutOrder.total().should("contain.text", "$375");
    });
  });

  describe("address validation", () => {
    beforeEach(() => {
      product1.visit();
      product1.addToCart().click();
      cart.checkout().click();
      checkout.visit();
    });

    it("should show an inline message for an invalid field", () => {
      cy.get("#state").clear().type("washington").blur();
      cy.get("#state-error").should(
        "contain.text",
        "Enter the 2-letter state code, e.g. CA",
      );
      cy.get("#state")
        .should("have.attr", "aria-invalid", "true")
        .and("have.attr", "aria-describedby", "state-error");

      cy.get("#state").clear().type("WA").blur();
      cy.get("#state").should("not.have.attr", "aria-invalid");
    });

    it("should stay on the form and summarise errors on submit", () => {
      cy.get("#zipCode").clear().type("abc");
      cy.get("#email").clear().type("notanemail");
      cy.get("#checkout-submit").click();

      cy.location("pathname").should("eq", "/checkout");
      cy.get("#error-summary").should("contain.text", "2 fields need attention");
      cy.focused().should("have.attr", "id", "zipCode");
      cy.get("#firstName").should("have.value", "John");
      cy.get("input[name=token]").should("not.exist");
    });

    it("should advance with valid data", () => {
      cy.get("#checkout-submit").click();
      cy.location("pathname").should("eq", "/checkout");
      cy.get("input[name=token]").should("exist");
    });
  });
});
