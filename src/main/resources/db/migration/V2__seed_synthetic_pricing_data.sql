-- ==============================================================================
-- Migration: V2__seed_synthetic_pricing_data.sql
-- Description: Seeds realistic synthetic test data across MCOM & BCOM tenants
-- Scenarios Tested:
--   1. 3-Tier Hierarchy: PRODUCT -> COLORWAY -> UPC
--   2. Default View: Base standing ticket prices
--   3. Current View: Active events (Product-level promo, Colorway override, UPC clearance)
--   4. Upcoming View: Scheduled future holiday promos
--   5. Price Precedence: UPC_SPECIFIC > COLORWAY_INHERITED > PRODUCT_INHERITED > BASE_TICKET
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. Seed Priceable Items (Tenant: MCOM)
-- Product 10001: Men's Classic-Fit Polo Shirt
-- ------------------------------------------------------------------------------
-- Product Level
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES (1, 'MCOM', 'PRODUCT', 10001, NULL, 10001, 'Club Room Men''s Classic-Fit Polo Shirt', '2025-01-15T00:00:00Z');

-- Colorway Level (Parent: Product 10001)
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES 
(2, 'MCOM', 'COLORWAY', 1001, 1, 10001, 'Black Polo', '2025-01-15T00:00:00Z'),
(3, 'MCOM', 'COLORWAY', 1002, 1, 10001, 'Navy Polo',  '2025-01-15T00:00:00Z');

-- UPC Level (Colorway 1001: Black Polo UPCs)
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES 
(4, 'MCOM', 'UPC', 100101, 2, 10001, 'Black Polo - Size S', '2025-01-15T00:00:00Z'),
(5, 'MCOM', 'UPC', 100102, 2, 10001, 'Black Polo - Size M', '2025-01-15T00:00:00Z'),
(6, 'MCOM', 'UPC', 100103, 2, 10001, 'Black Polo - Size L', '2025-01-15T00:00:00Z');

-- UPC Level (Colorway 1002: Navy Polo UPCs)
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES 
(7, 'MCOM', 'UPC', 100201, 3, 10001, 'Navy Polo - Size S', '2025-01-15T00:00:00Z'),
(8, 'MCOM', 'UPC', 100202, 3, 10001, 'Navy Polo - Size M', '2025-01-15T00:00:00Z'),
(9, 'MCOM', 'UPC', 100203, 3, 10001, 'Navy Polo - Size L', '2025-01-15T00:00:00Z');

-- ------------------------------------------------------------------------------
-- 2. Seed Priceable Items (Tenant: BCOM)
-- Product 20001: 100% Cashmere Crewneck Sweater
-- ------------------------------------------------------------------------------
-- Product Level
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES (10, 'BCOM', 'PRODUCT', 20001, NULL, 20001, 'Aqua 100% Cashmere Crewneck Sweater', '2025-08-01T00:00:00Z');

-- Colorway Level (Parent: Product 20001)
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES 
(11, 'BCOM', 'COLORWAY', 2001, 10, 20001, 'Ivory Cashmere', '2025-08-01T00:00:00Z'),
(12, 'BCOM', 'COLORWAY', 2002, 10, 20001, 'Camel Cashmere', '2025-08-01T00:00:00Z');

-- UPC Level (Colorway 2001 & 2002 UPCs)
INSERT INTO priceable_items (priceable_item_id, tenant_code, priceable_item_type, business_id, parent_priceable_item_id, root_product_id, item_name, first_available_purchase_date)
VALUES 
(13, 'BCOM', 'UPC', 200101, 11, 20001, 'Ivory Cashmere - Size XS', '2025-08-01T00:00:00Z'),
(14, 'BCOM', 'UPC', 200102, 11, 20001, 'Ivory Cashmere - Size S',  '2025-08-01T00:00:00Z'),
(15, 'BCOM', 'UPC', 200201, 12, 20001, 'Camel Cashmere - Size S',  '2025-08-01T00:00:00Z'),
(16, 'BCOM', 'UPC', 200202, 12, 20001, 'Camel Cashmere - Size M',  '2025-08-01T00:00:00Z');

-- Reset Sequence for priceable_items
SELECT setval('priceable_items_priceable_item_id_seq', 16, true);


-- ------------------------------------------------------------------------------
-- 3. Seed Base Standing Ticket Prices (item_base_prices)
-- ------------------------------------------------------------------------------
INSERT INTO item_base_prices (priceable_item_id, ticket_price, ticket_price_unaltered, owned_price, suggested_retail_price)
VALUES 
-- MCOM Polo Items ($49.50 ticket)
(1, 49.50, 49.50, 18.00, 49.50),
(2, 49.50, 49.50, 18.00, 49.50),
(3, 49.50, 49.50, 18.00, 49.50),
(4, 49.50, 49.50, 18.00, 49.50),
(5, 49.50, 49.50, 18.00, 49.50),
(6, 49.50, 49.50, 18.00, 49.50),
(7, 49.50, 49.50, 18.00, 49.50),
(8, 49.50, 49.50, 18.00, 49.50),
(9, 49.50, 49.50, 18.00, 49.50),

-- BCOM Cashmere Items ($198.00 ticket)
(10, 198.00, 198.00, 65.00, 198.00),
(11, 198.00, 198.00, 65.00, 198.00),
(12, 198.00, 198.00, 65.00, 198.00),
(13, 198.00, 198.00, 65.00, 198.00),
(14, 198.00, 198.00, 65.00, 198.00),
(15, 198.00, 198.00, 65.00, 198.00),
(16, 198.00, 198.00, 65.00, 198.00);


-- ------------------------------------------------------------------------------
-- 4. Seed Price Events (price_events)
-- ------------------------------------------------------------------------------
INSERT INTO price_events (price_event_id, tenant_code, price_change_number, event_type, start_time, end_time, sale_value, event_code, event_code_desc)
VALUES 
-- Event 1: Active Fall Markdown Event (Current)
(1, 'MCOM', 'PCN-2026-FALL-01', 'MARKDOWN', NOW() - INTERVAL '10 days', NOW() + INTERVAL '20 days', 14.51, 'FALL26', 'Fall Season Promotional Event'),

-- Event 2: Active Clearance Permanent Markdown (Current)
(2, 'MCOM', 'PCN-2026-CLR-02', 'CLEARANCE', NOW() - INTERVAL '5 days', NULL, 29.51, 'CLRPERM', 'Permanent Markdown Clearance'),

-- Event 3: Scheduled Upcoming Holiday Event (Upcoming)
(3, 'MCOM', 'PCN-2026-HOL-03', 'PROMO', NOW() + INTERVAL '15 days', NOW() + INTERVAL '45 days', 24.51, 'HOL26', 'Holiday Early Bird Promo'),

-- Event 4: Past Expired Summer Event (Historical)
(4, 'MCOM', 'PCN-2026-SUM-04', 'MARKDOWN', NOW() - INTERVAL '60 days', NOW() - INTERVAL '30 days', 9.51, 'SUM26', 'Summer Blowout Sale'),

-- Event 5: Active Bloomingdale's Friends & Family (Current)
(5, 'BCOM', 'PCN-2026-BCOM-FF', 'PROMO', NOW() - INTERVAL '3 days', NOW() + INTERVAL '10 days', 49.50, 'FFBCOM', 'Friends & Family 25% Off');

SELECT setval('price_events_price_event_id_seq', 5, true);


-- ------------------------------------------------------------------------------
-- 5. Seed Price Schedules (price_schedules)
-- Demonstrating the 3-Tier Precedence & Inheritance Scenarios
-- ------------------------------------------------------------------------------

-- Scenario A: Product 10001 active promo ($34.99)
-- Applied at Product level (Item ID 1).
-- Inherited by Colorway 1001 (Black) and its UPCs (100102, 100103).
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(1, 1, NOW() - INTERVAL '10 days', NOW() + INTERVAL '20 days', 49.50, 34.99, 14.51, FALSE);

-- Scenario B: Colorway 1002 (Navy) override promo ($29.99)
-- Applied specifically to Colorway 1002 (Item ID 3) under Event 1.
-- Overrides the Product price ($34.99) for Navy.
-- Inherited by all Navy UPCs (Item IDs 7, 8, 9).
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(1, 3, NOW() - INTERVAL '10 days', NOW() + INTERVAL '20 days', 49.50, 29.99, 19.51, FALSE);

-- Scenario C: UPC 100101 (Black / S) Clearance Override ($19.99)
-- Applied specifically to UPC 100101 (Item ID 4) under Event 2 (Clearance).
-- Overrides parent Black colorway price ($34.99).
-- Sibling UPCs (100102 M, 100103 L) continue inheriting parent $34.99!
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(2, 4, NOW() - INTERVAL '5 days', NULL, 49.50, 19.99, 29.51, FALSE);

-- Scenario D: Scheduled Holiday Event (Upcoming View)
-- Product 10001 has future price $24.99 starting in 15 days.
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(3, 1, NOW() + INTERVAL '15 days', NOW() + INTERVAL '45 days', 49.50, 24.99, 24.51, FALSE);

-- Scenario E: Expired Summer Event (Historical View)
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(4, 1, NOW() - INTERVAL '60 days', NOW() - INTERVAL '30 days', 49.50, 39.99, 9.51, FALSE);

-- Scenario F: BCOM Cashmere Sweater Friends & Family Promo ($148.50)
-- Applied to Product 20001 (Item ID 10)
INSERT INTO price_schedules (price_event_id, priceable_item_id, start_time, end_time, price_original, price_retail, sale_value, disabled_flag)
VALUES 
(5, 10, NOW() - INTERVAL '3 days', NOW() + INTERVAL '10 days', 198.00, 148.50, 49.50, FALSE);


-- ------------------------------------------------------------------------------
-- 6. Seed Ingestion Audit Fixtures (ingestion_runs & ingestion_watermarks)
-- ------------------------------------------------------------------------------
INSERT INTO ingestion_watermarks (dataset_name, last_watermark, updated_at)
VALUES 
('MCOM_PRICING_VIEWS', '2026-12-01T02:00:00Z', NOW()),
('BCOM_PRICING_VIEWS', '2026-12-01T02:00:00Z', NOW());

INSERT INTO ingestion_runs (run_id, run_type, status, start_time, end_time, source_watermark, rows_extracted, rows_inserted, rows_updated, rows_unchanged, rows_rejected)
VALUES 
('RUN-20261201-020000-MCOM', 'FULL', 'SUCCEEDED', NOW() - INTERVAL '6 hours', NOW() - INTERVAL '5 hours 50 minutes', '2026-12-01T02:00:00Z', 9, 9, 0, 0, 0),
('RUN-20261201-021000-BCOM', 'FULL', 'SUCCEEDED', NOW() - INTERVAL '5 hours 45 minutes', NOW() - INTERVAL '5 hours 38 minutes', '2026-12-01T02:10:00Z', 7, 7, 0, 0, 0);
