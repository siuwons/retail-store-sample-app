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

package com.amazon.sample.orders.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazon.sample.orders.entities.OrderEntity;
import com.amazon.sample.orders.entities.OrderItemEntity;
import com.amazon.sample.orders.entities.ShippingAddressEntity;
import com.amazon.sample.orders.repositories.OrderRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OrderItemPersistenceTests {

  @Autowired
  OrderRepository orderRepository;

  @Test
  void shouldPersistProductIdAndUnitCostOfItems() {
    var order = new OrderEntity(
      List.of(
        new OrderItemEntity("prod-1", 3, 250, 750),
        new OrderItemEntity("prod-2", 1, 10, 10)
      ),
      new ShippingAddressEntity(
        "A",
        "B",
        "a@b.com",
        "x",
        null,
        "y",
        "1",
        "S"
      )
    );

    var saved = orderRepository.save(order);
    var items = orderRepository.findById(saved.getId()).orElseThrow().getItems();

    assertEquals(2, items.size());
    assertEquals("prod-1", items.get(0).getProductId());
    assertEquals(250, items.get(0).getUnitCost());
    assertEquals("prod-2", items.get(1).getProductId());
  }
}
