import Cart from "../pages/Cart";
import Product from "../pages/Product";

const cart = new Cart();
const product = new Product("d27cf49f-b689-4a75-a249-d373e0330bb5");

describe("testing cart", () => {
  beforeEach(() => {
    product.visit();
    product.addToCart().click();
  });

  it("should visit cart", () => {
    cart.visit();
  });

  it("should display items", () => {
    cart.items().its("length").should("eq", 1);

    cart
      .items()
      .first()
      .find(".item-name")
      .should("contain.text", "The Quiet Quill");

    cart.subtotal().should("contain.text", "$150");
  });

  it("should open checkout", () => {
    cart.checkout().click();

    cy.url().should("contain", "/checkout");
  });

  it("should change quantity with the stepper", () => {
    cart.items().first().find(".item-quantity").should("have.value", "1");
    cart.items().first().find(".qty-increase").click();
    cart.items().first().find(".item-quantity").should("have.value", "2");
    cart.items().first().find(".qty-decrease").should("not.be.disabled");
  });

  it("should remove an item and undo", () => {
    cart.items().first().find(".remove-item").click();
    cart.items().should("have.length", 0);
    cy.get("#browse-gadgets").should("have.attr", "href", "/catalog");
    cy.get(".cart-undo").click();
    cart.items().should("have.length", 1);
  });
});
