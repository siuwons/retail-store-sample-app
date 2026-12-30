import Catalog from "../pages/Catalog";

const catalog = new Catalog();

const prices = () =>
  catalog.cards().then(($cards) =>
    [...$cards].map((c) => Number(c.innerText.match(/\$([\d,]+)/)[1].replace(/,/g, "")))
  );

describe("catalog search, sort and price filter", () => {
  it("shows labelled search, sort and price controls by default", () => {
    catalog.visit();

    cy.get('input[name="keyword"][type="search"]').should("be.visible");
    cy.get('label[for="catalog-keyword"]').should("be.visible");
    cy.get('select[name="order"]').should("be.visible");
    cy.get('select[name="price"]').should("be.visible");
    cy.get('[role="status"]').contains("results");
  });

  it("finds products by keyword and keeps it in the URL", () => {
    catalog.visit();

    cy.get('input[name="keyword"]').type("shoe");
    cy.get('button[type="submit"]').contains("Search").click();

    cy.url().should("include", "keyword=shoe");
    cy.contains("Showing results for").should("be.visible");
    cy.get('input[name="keyword"]').should("have.value", "shoe");
    cy.get('[role="status"]').contains("result");
  });

  it("shows a message naming the filters and clears them", () => {
    cy.visit("/catalog?keyword=xyznonexistent123");

    cy.contains("No gadgets match").should("contain", "xyznonexistent123");
    cy.contains("a", "Clear filters").first().click();

    cy.url().should("not.include", "keyword");
    catalog.cards().should("have.length.greaterThan", 0);
  });

  it("sorts the whole result set by price, across pages", () => {
    cy.visit("/catalog?order=price_asc");
    cy.get('select[name="order"]').should("have.value", "price_asc");
    prices().then((first) => {
      cy.visit("/catalog?order=price_asc&page=2");
      prices().then((second) => {
        const all = [...first, ...second];
        expect(all).to.deep.equal([...all].sort((a, b) => a - b));
      });
    });
  });

  it("filters by price range", () => {
    cy.visit("/catalog?price=under-100");
    cy.get('select[name="price"]').should("have.value", "under-100");
    prices().then((p) => {
      expect(p.length).to.be.greaterThan(0);
      p.forEach((v) => expect(v).to.be.lessThan(100));
    });

    cy.visit("/catalog?price=1000-plus");
    prices().then((p) => p.forEach((v) => expect(v).to.be.at.least(1000)));
  });

  it("combines keyword, category, sort and price, and paginator keeps them", () => {
    cy.visit("/catalog?order=price_desc&price=under-1000");
    cy.get(".pagination a[href*='page=2']").first().should("have.attr", "href")
      .and("include", "order=price_desc")
      .and("include", "price=under-1000");

    cy.get(".category-menu a").contains("Food").click();
    cy.url().should("include", "order=price_desc").and("include", "tag=");
  });
});
