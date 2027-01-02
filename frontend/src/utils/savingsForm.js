// Savings forms: validation with the API's limits, request bodies, and the text for
// each field. The same text is shown whether the form or the API rejected the field.
// Relative imports: `npm test` runs in Node, which does not know the `@/` alias.
import { LIMITS } from '../constants/savings.js'

// The rounding only removes floating-point noise: 1.13 * 10 is 11.299999999999999 and
// 0.7 / 10 is 0.06999999999999999. The field holds at most 2 decimals, so a typed quantity
// is never rounded: 1.25 phân stays 0.125 chỉ, which the form rejects.
export function toChi(value, unit) {
  if (value == null) return null
  if (unit === 'PHAN') return Math.round(value * 100) / 1000
  return unit === 'LUONG' ? Math.round(value * 1000) / 100 : value
}

const isWhole = (value, min, max) => Number.isInteger(value) && value >= min && value <= max

const isDecimal = (value, max) =>
  typeof value === 'number' && value > 0 && value <= max && Math.round(value * 100) / 100 === value

// ISO dates compare as text.
const isDate = (value, min, max) =>
  /^\d{4}-\d{2}-\d{2}$/.test(value || '') && value >= min && value <= max

const text = (value) => (value || '').trim() || null
const fits = (value, max) => (text(value) || '').length <= max

// Names of the fields whose check is false.
const failed = (checks) => Object.keys(checks).filter(field => !checks[field])

const message = (name, params = {}) => ({ key: `savings.invalid.${name}`, params })

const earlier = (a, b) => (b && b < a ? b : a)

// Each form: `check` returns the invalid field names, `messages` their texts and `body`
// the request. Field names are those of the API.

// context: { today, sellDate } — sellDate is null unless the holding is sold.
export const goldForm = {
  check: (form, { today, sellDate }) => failed({
    quantityChi:    isDecimal(toChi(form.quantity, form.unit), LIMITS.quantityChi),
    buyPricePerChi: isWhole(form.buyPricePerChi, 1, LIMITS.pricePerChi),
    buyDate:        isDate(form.buyDate, LIMITS.minDate, earlier(today, sellDate)),
    shop:           fits(form.shop, LIMITS.name),
    note:           fits(form.note, LIMITS.note),
  }),
  messages: ({ sellDate }) => ({
    goldType:       message('goldType'),
    quantityChi:    message('quantityChi', { max: LIMITS.quantityChi }),
    buyPricePerChi: message('price', { max: LIMITS.pricePerChi }),
    buyDate:        message(sellDate ? 'buyDateSold' : 'buyDate'),
    shop:           message('tooLong', { max: LIMITS.name }),
    note:           message('tooLong', { max: LIMITS.note }),
  }),
  body: (form) => ({
    goldType:       form.goldType,
    quantityChi:    toChi(form.quantity, form.unit),
    buyPricePerChi: form.buyPricePerChi,
    buyDate:        form.buyDate,
    shop:           text(form.shop),
    note:           text(form.note),
  }),
}

// context: { today, holding }
export const saleForm = {
  check: (form, { today, holding }) => failed({
    quantityChi:     isDecimal(toChi(form.quantity, form.unit), holding.quantityChi),
    sellPricePerChi: isWhole(form.sellPricePerChi, 1, LIMITS.pricePerChi),
    sellDate:        isDate(form.sellDate, holding.buyDate, today),
  }),
  messages: ({ holding }) => ({
    quantityChi:     message('sellQuantity', { max: holding.quantityChi }),
    sellPricePerChi: message('price', { max: LIMITS.pricePerChi }),
    sellDate:        message('sellDate'),
  }),
  body: (form) => ({
    quantityChi:     toChi(form.quantity, form.unit),
    sellDate:        form.sellDate,
    sellPricePerChi: form.sellPricePerChi,
  }),
}

export const priceForm = {
  check: (form) => failed({ pricePerChi: isWhole(form.pricePerChi, 1, LIMITS.pricePerChi) }),
  messages: () => ({ pricePerChi: message('price', { max: LIMITS.pricePerChi }) }),
  body: (form) => ({ pricePerChi: form.pricePerChi }),
}

// context: { withdrawnDate } — null unless the deposit is withdrawn.
export const depositForm = {
  check: (form, { withdrawnDate }) => failed({
    bankName:     !!text(form.bankName) && fits(form.bankName, LIMITS.name),
    accountLast4: fits(form.accountLast4, LIMITS.accountLast4),
    principal:    isWhole(form.principal, 1, LIMITS.principal),
    annualRate:   isDecimal(form.annualRate, LIMITS.annualRate),
    termMonths:   isWhole(form.termMonths, 1, LIMITS.termMonths),
    startDate:    isDate(form.startDate, LIMITS.minDate, earlier(LIMITS.maxStartDate, withdrawnDate)),
    note:         fits(form.note, LIMITS.note),
  }),
  messages: ({ withdrawnDate }) => ({
    bankName:       message('bankName', { max: LIMITS.name }),
    accountLast4:   message('accountLast4', { max: LIMITS.accountLast4 }),
    principal:      message('principal', { max: LIMITS.principal }),
    annualRate:     message('annualRate', { max: LIMITS.annualRate }),
    termMonths:     message('termMonths', { max: LIMITS.termMonths }),
    startDate:      message(withdrawnDate ? 'startDateWithdrawn' : 'startDate'),
    interestPayout: message('interestPayout'),
    note:           message('tooLong', { max: LIMITS.note }),
  }),
  body: (form) => ({
    bankName:       text(form.bankName),
    accountLast4:   text(form.accountLast4),
    principal:      form.principal,
    annualRate:     form.annualRate,
    termMonths:     form.termMonths,
    startDate:      form.startDate,
    interestPayout: form.interestPayout,
    note:           text(form.note),
  }),
}

// context: { today, deposit }
export const withdrawalForm = {
  check: (form, { today, deposit }) => failed({
    withdrawnDate:   isDate(form.withdrawnDate, deposit.startDate, today),
    withdrawnAmount: isWhole(form.withdrawnAmount, 0, LIMITS.withdrawnAmount),
  }),
  messages: () => ({
    withdrawnDate:   message('withdrawnDate'),
    withdrawnAmount: message('withdrawnAmount', { max: LIMITS.withdrawnAmount }),
  }),
  body: (form) => ({ withdrawnDate: form.withdrawnDate, withdrawnAmount: form.withdrawnAmount }),
}

const DEPOSIT_INPUTS = [
  'bankName', 'accountLast4', 'principal', 'annualRate', 'termMonths', 'startDate',
  'interestPayout', 'note', 'withdrawnDate', 'withdrawnAmount',
]

// Whether a record differs from the copy a dialog was opened with. Calculated fields do
// not count: they also change with the date and the gold price.
//   opened, latest   the two copies; latest is undefined when the record is gone
//   needs            status the action requires, or null for an edit
// Returns 'gone' when the action no longer applies, 'changed' when the form is stale,
// otherwise ''.
export function recordConflict(opened, latest, needs = null) {
  if (!opened) return '' // adding: nothing to conflict with
  if (!latest || (needs && !needs.includes(latest.status))) return 'gone'
  const same = 'version' in opened
    ? opened.version === latest.version
    : DEPOSIT_INPUTS.every(field => opened[field] === latest[field])
  return same ? '' : 'changed'
}
