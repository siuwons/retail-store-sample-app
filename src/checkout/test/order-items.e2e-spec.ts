import { mapOrderItems } from '../src/checkout/orders/mapOrderItems';
import { ObjectSerializer } from '../src/clients/orders/model/models';

describe('mapOrderItems', () => {
  const items = [
    { id: 'prod-1', name: 'Name1', quantity: 3, price: 250, totalCost: 750 },
  ];

  it('maps id and price to productId and unitCost', () => {
    expect(mapOrderItems(items)).toEqual([
      { productId: 'prod-1', quantity: 3, unitCost: 250, totalCost: 750 },
    ]);
  });

  it('serializes the orders API wire names with values preserved', () => {
    expect(
      ObjectSerializer.serialize(mapOrderItems(items), 'Array<OrderItem>'),
    ).toEqual([
      { productId: 'prod-1', quantity: 3, unitCost: 250, totalCost: 750 },
    ]);
  });
});
