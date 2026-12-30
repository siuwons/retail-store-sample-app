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

package com.amazon.sample.ui.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;

@SpringBootTest
@AutoConfigureWebTestClient
class HeaderTests {

  private static final String SESSION = "header-test";

  @Autowired
  private WebTestClient client;

  @Test
  void headerShowsStoreNameAndMarksCurrentSection() {
    assertMarks("/", "menu-home page");
    assertMarks("/catalog", "menu-catalog page");
    assertMarks("/catalog?tag=clothing", "menu-catalog page");
    assertMarks(
      "/catalog/d4edfedb-dbe9-4dd9-aae8-009489394955",
      "menu-catalog true"
    );
    assertMarks("/cart", "go-cart page");
    // checkout redirects to /cart when the cart is empty (#19)
    client
      .post()
      .uri("/cart")
      .cookie("SESSIONID", SESSION)
      .body(
        BodyInserters.fromFormData(
          "productId",
          "d4edfedb-dbe9-4dd9-aae8-009489394955"
        ).with("quantity", "1")
      )
      .exchange()
      .expectStatus()
      .is3xxRedirection();
    assertMarks("/checkout", "");
  }

  private void assertMarks(String path, String expected) {
    String html = client
      .get()
      .uri(path)
      .cookie("SESSIONID", SESSION)
      // without it "/" answers with the ASCII art page meant for curl
      .accept(MediaType.TEXT_HTML)
      .exchange()
      .expectStatus()
      .isOk()
      .expectBody(String.class)
      .returnResult()
      .getResponseBody();
    String nav = html.substring(html.indexOf("<nav"), html.indexOf("</nav>"));

    assertThat(nav).contains(">Gadget Repository</span").contains(">Catalog</a");
    // "id value" for every header link carrying aria-current
    String marked = Pattern.compile("<a\\s[^>]*aria-current=[^>]*>")
      .matcher(nav)
      .results()
      .map(m ->
        attribute(m.group(), "id") + " " + attribute(m.group(), "aria-current")
      )
      .reduce("", String::concat);

    assertThat(marked).as(path).isEqualTo(expected);
  }

  private static String attribute(String tag, String name) {
    return tag.replaceAll("(?s).*\\s" + name + "=\"([^\"]*)\".*", "$1");
  }
}
