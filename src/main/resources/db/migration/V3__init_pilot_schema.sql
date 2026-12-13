-- ==============================================================================
-- Migration: V3__init_pilot_schema.sql
-- Description: Introduces the 2-Table Read-Optimized PIM Pilot Schema
--   1. PRICE_EVENT_TYPE: Static lookup for UI badge styling and labels
--   2. LOCATION_CHANNEL_REF: Static lookup mapping loc_nbr (875/959) to division (MCOM/BCOM)
--   3. CATALOG_ITEM_MASTER: PIM Master Catalog mapping Product -> Colorway -> UPC
--   4. UPC_PRICE_SNAPSHOT: Read-optimized 30-day forward BigQuery price timeline
-- ==============================================================================

-- 1. Static Lookup: PRICE_EVENT_TYPE
CREATE TABLE IF NOT EXISTS price_event_type (
    price_type_code         VARCHAR(30) PRIMARY KEY,
    display_name            VARCHAR(50) NOT NULL,
    category                VARCHAR(30) NOT NULL,
    permanent_flag          CHAR(1) DEFAULT 'N' NOT NULL,
    ui_badge_style          VARCHAR(30),
    description             VARCHAR(255)
);

-- 2. Static Lookup: LOCATION_CHANNEL_REF
CREATE TABLE IF NOT EXISTS location_channel_ref (
    loc_nbr                 INTEGER PRIMARY KEY,
    division                VARCHAR(10) NOT NULL,
    channel_name            VARCHAR(50) NOT NULL,
    currency_code           VARCHAR(3) DEFAULT 'USD' NOT NULL,
    timezone                VARCHAR(50) DEFAULT 'America/New_York' NOT NULL
);

-- 3. Table 1: PIM Master Catalog Table (CATALOG_ITEM_MASTER)
CREATE TABLE IF NOT EXISTS catalog_item_master (
    upc_nbr                 VARCHAR(20) NOT NULL,
    product_id              BIGINT NOT NULL,
    colorway_id             BIGINT NOT NULL,
    color_name              VARCHAR(50),
    tenant_code             VARCHAR(10) NOT NULL,
    division_id             INTEGER,
    dept_id                 INTEGER,
    brand_name              VARCHAR(100),
    active_flag             CHAR(1) DEFAULT 'Y' NOT NULL,
    created_at              TIMESTAMPTZ DEFAULT NOW() NOT NULL,
    last_updated            TIMESTAMPTZ DEFAULT NOW() NOT NULL,
    CONSTRAINT pk_catalog_item_master PRIMARY KEY (upc_nbr, tenant_code)
);

CREATE INDEX IF NOT EXISTS idx_catalog_product ON catalog_item_master (product_id, tenant_code);
CREATE INDEX IF NOT EXISTS idx_catalog_colorway ON catalog_item_master (colorway_id, tenant_code);

-- 4. Table 2: BigQuery Price Snapshot Table (UPC_PRICE_SNAPSHOT)
CREATE TABLE IF NOT EXISTS upc_price_snapshot (
    price_snapshot_id       BIGSERIAL PRIMARY KEY,
    snapshot_date           DATE NOT NULL,
    loc_nbr                 INTEGER NOT NULL,
    division                VARCHAR(10) NOT NULL,
    sku_upc_nbr             VARCHAR(20) NOT NULL,
    price_type              VARCHAR(30) NOT NULL,
    event_id                VARCHAR(50),
    event_name              VARCHAR(150),
    first_ticket_price      NUMERIC(10,2) NOT NULL,
    best_price              NUMERIC(10,2) NOT NULL,
    prior_price             NUMERIC(10,2),
    display_code            VARCHAR(50),
    start_ts                TIMESTAMPTZ NOT NULL,
    end_ts                  TIMESTAMPTZ,
    first_markdown_date     DATE,
    sale_value              NUMERIC(10,2),
    intermediate_price      NUMERIC(10,2),
    intermediate_sale_value NUMERIC(10,2),
    active_flag             CHAR(1) DEFAULT 'Y' NOT NULL,
    created_at              TIMESTAMPTZ DEFAULT NOW() NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_upc_price_timeline 
    ON upc_price_snapshot (sku_upc_nbr, loc_nbr, active_flag, start_ts, end_ts);

CREATE INDEX IF NOT EXISTS idx_upc_snapshot_mgmt 
    ON upc_price_snapshot (snapshot_date, active_flag);
