// What the text of a savings number field means. The whole text is read at once, however
// it got there, and either is clearly one number or is not used at all.
//   whole    whole đồng: `.`, `,` and spaces can only group thousands
//   rate     percent, and months: `.` and `,` are both the decimal separator
import { formatNumber } from '../i18n/format.js'
import { locale } from '../i18n/locale.js'

const CURRENCY = '(?:₫|đ|vnđ|vnd)?'
const WHOLE = new RegExp(`^${CURRENCY}\\s*(\\d+|[1-9]\\d{0,2}([., ])\\d{3}(?:\\2\\d{3})*)(?:([.,])0{1,2})?\\s*${CURRENCY}$`, 'i')
const DECIMAL = /^(\d+[.,]?\d*|[.,]\d+)$/

const readers = {
  // Thousands may be grouped in either language's way. A zero fraction needs a grouped
  // amount with another separator: 500.00 can be an unfinished 500.000, and one stray key
  // makes 5000.00 of 500000.
  whole(text) {
    const [, amount, grouping, decimal] = WHOLE.exec(text) || []
    if (!amount || (decimal && (!grouping || grouping === decimal))) return null
    return amount.replace(/\D/g, '')
  },
  rate: (text) => readers.months(text.replace(/\s*%$/, '')),
  months: (text) => DECIMAL.exec(text)?.[1].replace(',', '.') ?? null,
}

// The number, null for an empty field, or NaN when the text is not clearly a number.
// NaN fails every check of the form, so such a text can never be saved.
export function readNumber(kind, text) {
  const clean = text.replace(/[\u00a0\u202f]/g, ' ').trim()
  if (!clean) return null
  const number = readers[kind](clean)
  // More than 15 digits cannot be held exactly.
  return number === null || number.replace('.', '').length > 15 ? NaN : Number(number)
}

export function numberText(kind, value, loc = locale.value) {
  if (value == null) return ''
  return formatNumber(value, { useGrouping: kind === 'whole', maximumFractionDigits: 15 }, loc)
}

// The account field after a paste or drop: a text that does not fit leaves its own end,
// because the field asks for the last characters.
export function lastCharacters(before, inserted, after, max) {
  const text = inserted.replace(/\s/g, '')
  const whole = before + text + after
  return whole.length <= max ? whole : text.slice(-max)
}
