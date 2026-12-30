// Typed amounts. English: `,` thousands and `.` decimal; Vietnamese the other way round.
// The other convention is never guessed: `1.500` would be ambiguous.
import { formatNumber } from './format.js'
import { locale } from './locale.js'

const MAX_DECIMALS = 2
const SEPARATORS = {
  en: { thousands: ',', decimal: '.' },
  vi: { thousands: '.', decimal: ',' },
}

// Splits into digits before and after the first decimal separator; `fraction` is null
// when there is none. Everything else is dropped.
function split(text, loc) {
  const [whole, ...rest] = String(text ?? '').split(SEPARATORS[loc].decimal)
  const digits = (part) => part.replace(/[^0-9]/g, '')
  return {
    whole: digits(whole),
    fraction: rest.length ? digits(rest.join('')).slice(0, MAX_DECIMALS) : null,
  }
}

const join = (whole, fraction, separator) =>
  fraction === null ? whole : `${whole}${separator}${fraction}`

export function sanitizeAmount(text, loc = locale.value) {
  const { whole, fraction } = split(text, loc)
  return join(whole, fraction, SEPARATORS[loc].decimal)
}

export function groupAmount(text, loc = locale.value) {
  const { whole, fraction } = split(text, loc)
  const { thousands, decimal } = SEPARATORS[loc]
  return join(whole.replace(/\B(?=(\d{3})+(?!\d))/g, thousands), fraction, decimal)
}

export function parseAmount(text, loc = locale.value) {
  const { whole, fraction } = split(text, loc)
  if (!whole && !fraction) return null
  return Number(`${whole || '0'}.${fraction || '0'}`)
}

export function amountToText(value, loc = locale.value) {
  if (value == null || value === '') return ''
  return formatNumber(value, { useGrouping: false, maximumFractionDigits: MAX_DECIMALS }, loc)
}

export function formatAmountInput(value, currency, loc = locale.value) {
  if (value == null || value === '') return ''
  return formatNumber(value, {
    minimumFractionDigits: currency === 'USD' || currency === 'EUR' ? 2 : 0,
    maximumFractionDigits: MAX_DECIMALS,
  }, loc)
}
