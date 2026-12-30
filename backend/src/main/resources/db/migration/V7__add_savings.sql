CREATE TABLE gold_holdings (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    couple_id          UUID          NOT NULL,
    gold_type          VARCHAR(20)   NOT NULL,
    quantity_chi       NUMERIC(7, 2) NOT NULL,
    buy_price_per_chi  NUMERIC(10, 0) NOT NULL,
    buy_date           DATE          NOT NULL,
    shop               VARCHAR(255),
    note               VARCHAR(1000),
    sell_date          DATE,
    sell_price_per_chi NUMERIC(10, 0),
    version            BIGINT        NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT gold_holdings_type_check
        CHECK (gold_type IN ('SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_18K', 'OTHER')),
    CONSTRAINT gold_holdings_quantity_check CHECK (quantity_chi > 0),
    CONSTRAINT gold_holdings_buy_price_check CHECK (buy_price_per_chi > 0),
    -- A holding is sold when both sale columns are set; there is no status column.
    CONSTRAINT gold_holdings_sale_complete_check
        CHECK ((sell_date IS NULL) = (sell_price_per_chi IS NULL)),
    CONSTRAINT gold_holdings_sell_price_check CHECK (sell_price_per_chi > 0),
    CONSTRAINT gold_holdings_sell_date_check CHECK (sell_date >= buy_date)
);

CREATE INDEX idx_gold_holdings_couple_id ON gold_holdings (couple_id);

-- No row for a type means its price was never set.
CREATE TABLE gold_prices (
    couple_id     UUID           NOT NULL,
    gold_type     VARCHAR(20)    NOT NULL,
    price_per_chi NUMERIC(10, 0) NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    PRIMARY KEY (couple_id, gold_type),
    CONSTRAINT gold_prices_type_check
        CHECK (gold_type IN ('SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_18K', 'OTHER')),
    CONSTRAINT gold_prices_price_check CHECK (price_per_chi > 0)
);

CREATE TABLE bank_deposits (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    couple_id        UUID           NOT NULL,
    bank_name        VARCHAR(255)   NOT NULL,
    account_last4    VARCHAR(4),
    principal        NUMERIC(12, 0) NOT NULL,
    annual_rate      NUMERIC(5, 2)  NOT NULL,
    term_months      SMALLINT       NOT NULL,
    start_date       DATE           NOT NULL,
    interest_payout  VARCHAR(20)    NOT NULL,
    note             VARCHAR(1000),
    withdrawn_date   DATE,
    withdrawn_amount NUMERIC(14, 0),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT bank_deposits_principal_check CHECK (principal > 0),
    CONSTRAINT bank_deposits_annual_rate_check CHECK (annual_rate > 0 AND annual_rate <= 100),
    CONSTRAINT bank_deposits_term_check CHECK (term_months BETWEEN 1 AND 120),
    CONSTRAINT bank_deposits_payout_check CHECK (interest_payout IN ('AT_MATURITY', 'MONTHLY')),
    -- A deposit is withdrawn when both withdrawal columns are set; there is no status column.
    CONSTRAINT bank_deposits_withdrawal_complete_check
        CHECK ((withdrawn_date IS NULL) = (withdrawn_amount IS NULL)),
    CONSTRAINT bank_deposits_withdrawn_amount_check CHECK (withdrawn_amount >= 0),
    CONSTRAINT bank_deposits_withdrawn_date_check CHECK (withdrawn_date >= start_date)
);

CREATE INDEX idx_bank_deposits_couple_id ON bank_deposits (couple_id);
