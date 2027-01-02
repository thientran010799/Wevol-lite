package com.wevol.savings.dto;

/** Limits and messages shared by the savings requests. */
final class SavingsRules {

    static final String GOLD_TYPES = "SJC_BAR|RING_9999|GOLD_24K|GOLD_23K|GOLD_18K|OTHER";
    static final String GOLD_TYPES_MESSAGE =
            "Gold type must be one of: SJC_BAR, RING_9999, GOLD_24K, GOLD_23K, GOLD_18K, OTHER";
    static final String PAYOUTS = "AT_MATURITY|MONTHLY";
    static final String PAYOUTS_MESSAGE = "Interest payout must be one of: AT_MATURITY, MONTHLY";

    // The maximums are not redundant with @Digits, whose digit count overflows on 1E2147483647.
    static final String MAX_QUANTITY = "99999.99";
    static final String QUANTITY_MESSAGE =
            "Quantity must be greater than 0, at most 99999.99 and have up to 2 decimals";
    static final String MAX_PRICE = "9999999999";
    static final String PRICE_MESSAGE =
            "Price must be a whole number greater than 0 and at most 9999999999";
    static final String MAX_PRINCIPAL = "999999999999";
    static final String PRINCIPAL_MESSAGE =
            "Principal must be a whole number greater than 0 and at most 999999999999";
    static final String MAX_WITHDRAWN = "99999999999999";
    static final String WITHDRAWN_MESSAGE =
            "Withdrawn amount must be a whole number from 0 to 99999999999999";
    static final String RATE_MESSAGE =
            "Annual rate must be greater than 0, at most 100 and have up to 2 decimals";
    static final String TERM_MESSAGE = "Term must be a whole number of months from 1 to 120";
    static final String VERSION_MESSAGE = "Version must be a whole number";

    // PostgreSQL text cannot hold a null character.
    static final String TEXT = "[^\\x00]*";
    static final String TEXT_MESSAGE = "Text contains an unsupported character";

    /** Trims, and turns blank text into null. */
    static String clean(String text) {
        if (text == null) {
            return null;
        }
        String stripped = text.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    private SavingsRules() {}
}
