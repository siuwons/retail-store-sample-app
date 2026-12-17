-- The list key of order_items was stored in product_id, overwriting the real
-- product id with the list index. Move the key to its own column.
alter table order_items add column if not exists item_index int;
update order_items set item_index = cast(product_id as int) where item_index is null;
