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

describe("mobile home (375x760)", () => {
  beforeEach(() => cy.viewport(375, 760));

  it("shows a product, search and category chips on the first screen", () => {
    home.visit();

    cy.get(".product-price").first().then(($p) => {
      expect($p[0].getBoundingClientRect().bottom).to.be.at.most(760);
    });
    cy.get("#home-categories a").should("have.length.greaterThan", 0);
    cy.get("#home-categories a").each(($a) => {
      expect($a[0].getBoundingClientRect().height).to.be.at.least(44);
    });
    cy.document().then((d) => {
      expect(d.documentElement.scrollWidth).to.eq(d.documentElement.clientWidth);
    });
  });

  it("searches the catalog by keyword", () => {
    home.visit();
    cy.get('label[for="home-keyword"]').should("exist");
    cy.get("#home-keyword").type("shoe{enter}");

    cy.url().should("include", "/catalog?keyword=shoe");
    cy.contains("Showing results for").should("be.visible");
  });
});
