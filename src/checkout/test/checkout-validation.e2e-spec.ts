/**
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

import { Test } from '@nestjs/testing';
import { INestApplication, ValidationPipe } from '@nestjs/common';
import request from 'supertest';
import { AppModule } from './../src/app.module';

const address = {
  firstName: 'A',
  lastName: 'B',
  email: 'a@b.com',
  address1: 'x',
  city: 'y',
  zip: '1',
  state: 'S',
};
const item = { id: 'p1', name: 'P', quantity: 1, price: 5 };

describe('Checkout request validation (e2e)', () => {
  let app: INestApplication;

  beforeAll(async () => {
    const moduleRef = await Test.createTestingModule({
      imports: [AppModule],
    }).compile();
    app = moduleRef.createNestApplication();
    app.useGlobalPipes(new ValidationPipe());
    await app.init();
  });

  afterAll(async () => {
    await app.close();
  });

  const update = (body: object) =>
    request(app.getHttpServer()).post('/checkout/v1/update').send(body);

  it('rejects an empty items array', () =>
    update({ items: [], shippingAddress: address }).expect(400));

  it('rejects a missing items array', () =>
    update({ shippingAddress: address }).expect(400));

  it('rejects quantity 0', () =>
    update({ items: [{ ...item, quantity: 0 }] }).expect(400));

  it('accepts quantity 1', () => update({ items: [item] }).expect(201));

  it('rejects an unknown deliveryOptionToken', () =>
    update({
      items: [item],
      shippingAddress: address,
      deliveryOptionToken: 'bogus',
    }).expect(400));

  it('accepts a known deliveryOptionToken', () =>
    update({
      items: [item],
      shippingAddress: address,
      deliveryOptionToken: 'priority-mail',
    }).expect(201));
});
