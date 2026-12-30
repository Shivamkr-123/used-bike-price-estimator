CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE bike_variants (
    id                BIGSERIAL PRIMARY KEY,
    brand             VARCHAR(80)    NOT NULL,
    model             VARCHAR(100)   NOT NULL,
    variant           VARCHAR(120)   NOT NULL,
    category          VARCHAR(20)    NOT NULL,
    engine_cc         INTEGER        NOT NULL,
    ex_showroom_price NUMERIC(12, 2) NOT NULL,
    price_label       VARCHAR(40)    NOT NULL DEFAULT 'illustrative',
    active            BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_bike_variant UNIQUE (brand, model, variant)
);

CREATE TABLE cities (
    id    BIGSERIAL PRIMARY KEY,
    name  VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    tier  INTEGER      NOT NULL CHECK (tier IN (1, 2, 3)),
    CONSTRAINT uq_city_state UNIQUE (name, state)
);

CREATE TABLE valuations (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT         NOT NULL REFERENCES users(id),
    variant_id              BIGINT         NOT NULL REFERENCES bike_variants(id),
    brand                   VARCHAR(80)    NOT NULL,
    model                   VARCHAR(100)   NOT NULL,
    variant                 VARCHAR(120)   NOT NULL,
    pricing_version         VARCHAR(20)    NOT NULL,
    ex_showroom_price       NUMERIC(12, 2) NOT NULL,
    depreciated_base_price  NUMERIC(12, 2) NOT NULL,
    market_price            NUMERIC(12, 0) NOT NULL,
    buy_price               NUMERIC(12, 0) NOT NULL,
    sell_price              NUMERIC(12, 0) NOT NULL,
    quick_sale_price        NUMERIC(12, 0) NOT NULL,
    confidence_score        INTEGER        NOT NULL,
    confidence_level        VARCHAR(10)    NOT NULL,
    inputs_json             TEXT           NOT NULL,
    breakdown_json          TEXT           NOT NULL,
    confidence_reasons_json TEXT           NOT NULL,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_valuations_user_created ON valuations(user_id, created_at DESC);
