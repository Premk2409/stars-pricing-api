-- ==============================================================================
-- Migration: V4__seed_pilot_data.sql
-- Description: Seeds reference data, PIM catalog hierarchy, and 30-day BigQuery 
--              pricing snapshots for Product 560825 (Levi's 501 Jeans)
-- ==============================================================================

-- 1. Reference Data: PRICE_EVENT_TYPE
INSERT INTO price_event_type (price_type_code, display_name, category, permanent_flag, ui_badge_style, description)
VALUES 
('REGULAR',   'Everyday Ticket Price',      'REGULAR',   'Y', 'badge-secondary', 'Standard non-promotional retail ticket price'),
('PROMO',     'Promotional Event',          'PROMOTION', 'N', 'badge-success',   'Temporary POS promotional discount with start/end dates'),
('CLEARANCE', 'Clearance Final Markdown',   'CLEARANCE', 'Y', 'badge-danger',    'Permanent clearance price reduction'),
('PERM',      'Permanent Price Reduction',  'REGULAR',   'Y', 'badge-primary',   'Permanent base ticket price change'),
('EDV',       'Everyday Value',             'REGULAR',   'Y', 'badge-info',      'Fixed non-promotional value pricing')
ON CONFLICT (price_type_code) DO NOTHING;

-- 2. Reference Data: LOCATION_CHANNEL_REF
INSERT INTO location_channel_ref (loc_nbr, division, channel_name, currency_code, timezone)
VALUES 
(875, 'MCOM', 'macys.com', 'USD', 'America/New_York'),
(959, 'BCOM', 'bloomingdales.com', 'USD', 'America/New_York')
ON CONFLICT (loc_nbr) DO NOTHING;

-- 3. Table 1 (PIM Catalog Master): Product 560825 (Levi's 501 Original Fit Jeans)
-- Colorway 142091: Black
INSERT INTO catalog_item_master (upc_nbr, product_id, colorway_id, color_name, tenant_code, division_id, dept_id, brand_name)
VALUES 
('070625891234', 560825, 142091, 'Black', 'MCOM', 15, 120, 'Levi''s'),
('070625891235', 560825, 142091, 'Black', 'MCOM', 15, 120, 'Levi''s'),
('070625891234', 560825, 142091, 'Black', 'BCOM', 15, 120, 'Levi''s')
ON CONFLICT (upc_nbr, tenant_code) DO NOTHING;

-- Colorway 142092: Red (Clearance Colorway)
INSERT INTO catalog_item_master (upc_nbr, product_id, colorway_id, color_name, tenant_code, division_id, dept_id, brand_name)
VALUES 
('070625891236', 560825, 142092, 'Red', 'MCOM', 15, 120, 'Levi''s'),
('070625891237', 560825, 142092, 'Red', 'MCOM', 15, 120, 'Levi''s')
ON CONFLICT (upc_nbr, tenant_code) DO NOTHING;

-- 4. Table 2 (BigQuery Price Snapshot): 30-Day Forward Feed for Product 560825

-- A. UPC 070625891234 (Black, Size M) - MCOM
-- Past / Yesterday: Regular Ticket $120.00
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891234', 'REGULAR', NULL, 'Everyday Regular Ticket', 120.00, 120.00, NULL, NULL, NOW() - INTERVAL '30 days', NOW() - INTERVAL '1 second', NULL, NULL, 'Y');

-- Present / Today: Winter Warm Up Promo $89.99 (Effective today for next 3 days)
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891234', 'PROMO', 'PCN-789012', 'Winter Warm Up Weekend', 120.00, 89.99, 120.00, 'WILL BE', NOW(), NOW() + INTERVAL '3 days', NULL, 25.00, 'Y');

-- Future: One Day Sale Special $79.99 (Effective in 5 days for 24 hours)
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891234', 'PROMO', 'PCN-790114', 'One Day Sale Special', 120.00, 79.99, 120.00, NULL, NOW() + INTERVAL '5 days', NOW() + INTERVAL '6 days', NULL, 33.33, 'Y');

-- B. UPC 070625891235 (Black, Size L) - MCOM
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891235', 'PROMO', 'PCN-789012', 'Winter Warm Up Weekend', 120.00, 89.99, 120.00, 'WILL BE', NOW(), NOW() + INTERVAL '3 days', NULL, 25.00, 'Y');

-- C. UPC 070625891236 (Red, Size M - Colorway Final Clearance) - MCOM
-- Clearance Markdown $59.99 (Permanent markdown)
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891236', 'CLEARANCE', 'PCN-788100', 'Clearance Final Markdown', 120.00, 59.99, 120.00, NULL, NOW() - INTERVAL '2 days', NULL, CURRENT_DATE - 2, 50.00, 'Y');

-- D. UPC 070625891237 (Red, Size L - Colorway Final Clearance) - MCOM
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 875, 'MCOM', '070625891237', 'CLEARANCE', 'PCN-788100', 'Clearance Final Markdown', 120.00, 59.99, 120.00, NULL, NOW() - INTERVAL '2 days', NULL, CURRENT_DATE - 2, 50.00, 'Y');

-- E. UPC 070625891234 (Black, Size M) - Bloomingdale's BCOM (loc_nbr 959)
INSERT INTO upc_price_snapshot 
(snapshot_date, loc_nbr, division, sku_upc_nbr, price_type, event_id, event_name, first_ticket_price, best_price, prior_price, display_code, start_ts, end_ts, first_markdown_date, sale_value, active_flag)
VALUES 
(CURRENT_DATE, 959, 'BCOM', '070625891234', 'PROMO', 'PCN-BCOM-4412', 'BCOM Friends & Family', 135.00, 99.99, 135.00, NULL, NOW(), NOW() + INTERVAL '3 days', NULL, 25.93, 'Y');
