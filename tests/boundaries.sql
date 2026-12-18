-- Optional fixtures for a disposable database only, after check.mjs
USE cateringbox_db;
INSERT INTO menu_items(name,unit_price,daily_limit) VALUES ('Boundary',40000,200);
SET @item = LAST_INSERT_ID();
INSERT INTO meal_orders(menu_item_id,company_name,delivery_date,quantity,unit_price,base_amount,status) VALUES
(@item,'Cap Test','2026-12-16',80,40000,3200000,'CONFIRMED'),
(@item,'Past Test','2026-12-15',10,40000,400000,'PENDING'),
(@item,'UI Delivery','2026-12-16',20,40000,800000,'CONFIRMED');
