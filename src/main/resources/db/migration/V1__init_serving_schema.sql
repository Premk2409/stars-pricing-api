-- ==============================================================================
-- Migration: V1__init_serving_schema.sql
-- Description: Creates the 4 core operational serving tables and ingestion audit tables
-- Database: PostgreSQL 16
-- Reference: TABLE_RELATIONS_AND_MIGRATION_DESIGN.md & GEMINI.md
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. Table: priceable_items
-- Unified 3-tier hierarchy registry: PRODUCT -> COLORWAY -> UPC
-- ------------------------------------------------------------------------------
CREATE TABLE priceable_items (
    priceable_item_id            BIGSERIAL PRIMARY KEY,
    tenant_code                  VARCHAR(8) NOT NULL,          -- 'MCOM' or 'BCOM'
    priceable_item_type          VARCHAR(16) NOT NULL,         -- 'PRODUCT', 'COLORWAY', 'UPC'
    business_id                  BIGINT NOT NULL,              -- Product ID, Colorway ID, or UPC numeric ID
    parent_priceable_item_id     BIGINT REFERENCES priceable_items(priceable_item_id) ON DELETE RESTRICT,
    root_product_id              BIGINT NOT NULL,              -- Root Product business_id for instant single-query rollups
    item_name                    VARCHAR(255),                 -- Product/Colorway title or variant description
    division_hard_limit          INT,
    division_soft_limit          INT,
    first_available_purchase_date TIMESTAMPTZ,
    created_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_tenant_type_business UNIQUE (tenant_code, priceable_item_type, business_id),
    CONSTRAINT chk_priceable_item_type CHECK (priceable_item_type IN ('PRODUCT', 'COLORWAY', 'UPC')),
    CONSTRAINT chk_tenant_code CHECK (tenant_code IN ('MCOM', 'BCOM'))
);

CREATE INDEX idx_priceable_items_lookup 
    ON priceable_items(tenant_code, priceable_item_type, business_id);

CREATE INDEX idx_priceable_items_parent 
    ON priceable_items(parent_priceable_item_id);

CREATE INDEX idx_priceable_items_root 
    ON priceable_items(tenant_code, root_product_id);


-- ------------------------------------------------------------------------------
-- 2. Table: item_base_prices
-- 1-to-1 baseline standing prices (Default price view)
-- ------------------------------------------------------------------------------
CREATE TABLE item_base_prices (
    base_price_id          BIGSERIAL PRIMARY KEY,
    priceable_item_id      BIGINT NOT NULL UNIQUE REFERENCES priceable_items(priceable_item_id) ON DELETE CASCADE,
    ticket_price           NUMERIC(10,2) NOT NULL,       -- Standard everyday ticket price
    ticket_price_unaltered NUMERIC(10,2),                -- Original unaltered ticket
    owned_price            NUMERIC(10,2),                -- Base owned cost / margin reference
    suggested_retail_price NUMERIC(10,2),                -- MSRP
    currency               VARCHAR(3) NOT NULL DEFAULT 'USD',
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_item_base_prices_item 
    ON item_base_prices(priceable_item_id);


-- ------------------------------------------------------------------------------
-- 3. Table: price_events
-- Promotional campaigns, markdowns, and PCNs (Price Change Numbers)
-- ------------------------------------------------------------------------------
CREATE TABLE price_events (
    price_event_id       BIGSERIAL PRIMARY KEY,
    tenant_code          VARCHAR(8) NOT NULL,
    price_change_number  VARCHAR(64) UNIQUE,           -- Unique PCN code
    event_type           VARCHAR(32) NOT NULL,         -- 'MARKDOWN', 'PROMO', 'TICKET', 'CLEARANCE'
    start_time           TIMESTAMPTZ NOT NULL,
    end_time             TIMESTAMPTZ,                  -- NULL indicates permanent markdown
    sale_value           NUMERIC(10,2),                -- Value off or fixed promotional rate
    auto_round_flag      BOOLEAN DEFAULT FALSE,
    mass_event_flag      BOOLEAN DEFAULT FALSE,
    event_code           VARCHAR(16),
    event_code_desc      VARCHAR(64),
    created_by           VARCHAR(64) NOT NULL DEFAULT 'SYSTEM',
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_event_tenant CHECK (tenant_code IN ('MCOM', 'BCOM'))
);

CREATE INDEX idx_price_events_pcn 
    ON price_events(price_change_number);

CREATE INDEX idx_price_events_dates 
    ON price_events(start_time, end_time);


-- ------------------------------------------------------------------------------
-- 4. Table: price_schedules
-- Resolved customer-facing retail prices per item during an event window
-- ------------------------------------------------------------------------------
CREATE TABLE price_schedules (
    schedule_id          BIGSERIAL PRIMARY KEY,
    price_event_id       BIGINT NOT NULL REFERENCES price_events(price_event_id) ON DELETE CASCADE,
    priceable_item_id    BIGINT NOT NULL REFERENCES priceable_items(priceable_item_id) ON DELETE CASCADE,
    start_time           TIMESTAMPTZ NOT NULL,
    end_time             TIMESTAMPTZ,                  -- NULL indicates permanent
    price_original       NUMERIC(10,2) NOT NULL,       -- Prior retail or ticket price
    price_retail         NUMERIC(10,2) NOT NULL,       -- Final effective customer price
    stored_value         NUMERIC(10,2),
    owned_value          NUMERIC(10,2),
    sale_value           NUMERIC(10,2),
    disabled_flag        BOOLEAN NOT NULL DEFAULT FALSE,
    schedulable_flag     BOOLEAN NOT NULL DEFAULT TRUE,
    not_applicable_flag  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_event_item UNIQUE (price_event_id, priceable_item_id)
);

CREATE INDEX idx_schedules_item_active 
    ON price_schedules(priceable_item_id, start_time, end_time) 
    WHERE disabled_flag IS FALSE;

CREATE INDEX idx_schedules_event 
    ON price_schedules(price_event_id);


-- ------------------------------------------------------------------------------
-- 5. Ingestion Audit Tables
-- Audit trail, watermark tracking, and rejected payload monitoring
-- ------------------------------------------------------------------------------
CREATE TABLE ingestion_runs (
    run_id               VARCHAR(64) PRIMARY KEY,      -- e.g. 'RUN-20261201-020000-MCOM'
    run_type             VARCHAR(16) NOT NULL,         -- 'FULL' or 'INCREMENTAL'
    status               VARCHAR(16) NOT NULL,         -- 'STARTED', 'SUCCEEDED', 'FAILED', 'PARTIAL'
    start_time           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    end_time             TIMESTAMPTZ,
    source_watermark     VARCHAR(128),                 -- BigQuery CDC timestamp or snapshot ID
    rows_extracted       BIGINT DEFAULT 0,
    rows_inserted        BIGINT DEFAULT 0,
    rows_updated         BIGINT DEFAULT 0,
    rows_unchanged       BIGINT DEFAULT 0,
    rows_rejected        BIGINT DEFAULT 0,
    error_summary        TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ingestion_watermarks (
    dataset_name         VARCHAR(64) PRIMARY KEY,      -- e.g. 'MCOM_PRICING_VIEWS'
    last_watermark       VARCHAR(128) NOT NULL,
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ingestion_errors (
    error_id             BIGSERIAL PRIMARY KEY,
    run_id               VARCHAR(64) REFERENCES ingestion_runs(run_id) ON DELETE CASCADE,
    record_identifier    VARCHAR(128),
    error_reason         TEXT NOT NULL,
    raw_payload          JSONB,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ingestion_errors_run 
    ON ingestion_errors(run_id);
