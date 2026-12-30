import Home from "../pages/Home";

const home = new Home();

describe("testing home page", () => {
  it("should visit home page", () => {
    home.visit();
    home.showNow().should("be.visible");
  });

  it("should navigate to home", () => {
    home.visit();
    home.home().click();

    home.showNow().should("be.visible");
  });

  it("should navigate to catalog", () => {
    home.visit();
    home.catalog().click();

    cy.url().should("include", "/catalog");
  });

  it("shows the store name and marks the current page in the header", () => {
    home.visit();
    cy.get("nav").contains("Gadget Repository");
    home.home().should("have.attr", "aria-current", "page");
    home.catalog().should("not.have.attr", "aria-current");

    home.catalog().click();
    home.catalog().should("have.text", "Catalog").and("have.attr", "aria-current", "page");
    home.home().should("not.have.attr", "aria-current");

    cy.visit("/catalog/d27cf49f-b689-4a75-a249-d373e0330bb5");
    home.catalog().should("have.attr", "aria-current", "true");

    cy.visit("/cart");
    cy.get("#go-cart").should("have.attr", "aria-current", "page");
    home.catalog().should("not.have.attr", "aria-current");
  });
});
