// Savings values and limits. They must match the backend (applicationDetail.md §8).
// Labels are translated: `savings.goldType.<value>` and `savings.payout.<value>`.
export const GOLD_TYPES = ['SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_23K', 'GOLD_18K', 'OTHER']

export const INTEREST_PAYOUTS = ['AT_MATURITY', 'MONTHLY']

// Quantity units in the form. The API takes chỉ only; 1 phân = 0.1 chỉ, 1 lượng = 10 chỉ.
export const GOLD_UNITS = ['PHAN', 'CHI', 'LUONG']

export const LIMITS = Object.freeze({
  quantityChi:     99_999.99,
  pricePerChi:     9_999_999_999,
  principal:       999_999_999_999,
  withdrawnAmount: 99_999_999_999_999,
  annualRate:      100,
  termMonths:      120,
  accountLast4:    4,
  name:            255, // shop, bank name
  note:            1000,
  minDate:         '1900-01-01',
  maxStartDate:    '2100-12-31',
})
