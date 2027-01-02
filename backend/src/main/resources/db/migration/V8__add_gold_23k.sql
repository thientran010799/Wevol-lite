ALTER TABLE gold_holdings
    DROP CONSTRAINT gold_holdings_type_check,
    ADD CONSTRAINT gold_holdings_type_check
        CHECK (gold_type IN ('SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_23K', 'GOLD_18K', 'OTHER'));

ALTER TABLE gold_prices
    DROP CONSTRAINT gold_prices_type_check,
    ADD CONSTRAINT gold_prices_type_check
        CHECK (gold_type IN ('SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_23K', 'GOLD_18K', 'OTHER'));
