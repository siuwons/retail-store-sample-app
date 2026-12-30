import Catalog from "../pages/Catalog";
import Cart from "../pages/Cart";

const catalog = new Catalog();

describe("testing catalog", () => {
  it("should visit catalog", () => {
    catalog.visit();
  });

  it("should display cards", () => {
    catalog.visit();

    catalog
      .cards()
      .first()
      .find(".product-name")
      .should("contain.text", "Aqua Ace GT");
    catalog.cards().its("length").should("eq", 6);
  });

  it("should add to cart", () => {
    catalog.visit();

    catalog.cards().first().find(".add-to-cart").click();

    new Cart().items().its("length").should("eq", 1);

    cy.url().should("contain", "/cart");
  });
});

describe("catalog active category, filter chips and empty states", () => {
  it("marks the active category and removes it with the chip", () => {
    cy.visit("/catalog?tag=clothing");

    cy.get(".category-menu a[aria-current='page']").should("have.length", 1);
    cy.get("#active-filters").contains("Category:").click();

    cy.url().should("not.include", "tag=");
    cy.get(".category-menu a[aria-current='page']").should("contain.text", "All Products");
  });

  it("explains an unknown category and offers a way out", () => {
    cy.visit("/catalog?tag=nonexistent");

    cy.get("#catalog-empty[role='status']").should("contain.text", "no category called");
    cy.contains("Clear all filters").should("be.visible");
    cy.contains("View all products").click();
    cy.get(".product-name").should("have.length.greaterThan", 0);
  });

  it("explains a page past the end", () => {
    cy.visit("/catalog?page=99");

    cy.get("#catalog-empty").should("contain.text", "Page 99 does not exist");
  });
});

describe("mobile catalog (375px)", () => {
  beforeEach(() => cy.viewport(375, 812));

  it("shows category chips, 44px tap targets and no page scroll", () => {
    cy.visit("/catalog?tag=clothing");

    cy.get(".category-menu a[aria-current='page']").should("have.length", 1);
    cy.get(".category-menu a").each(($a) => {
      expect($a[0].getBoundingClientRect().height).to.be.at.least(44);
    });
    cy.get(".add-to-cart").each(($b) => {
      expect($b[0].getBoundingClientRect().height).to.be.at.least(44);
    });
    cy.document().then((d) => {
      expect(d.documentElement.scrollWidth).to.eq(d.documentElement.clientWidth);
    });
  });

  it("shows the cart bar only when the cart has items", () => {
    cy.visit("/catalog");
    cy.get("#cart-bar").should("not.exist");

    cy.get(".add-to-cart").first().click();
    cy.visit("/catalog");
    cy.get("#cart-bar").should("be.visible").and("contain.text", "View Loadout");

    cy.visit("/cart");
    cy.get("#cart-bar").should("not.exist");

    cy.visit("/checkout");
    cy.get("#cart-bar").should("not.exist");
  });
});
