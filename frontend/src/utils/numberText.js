// Text rules of the savings number fields. An edit either gives exactly the number that
// was entered or is refused; it never turns into another number.
//   whole     whole đồng: `.` and `,` can only group thousands
//   decimal   a small number (rate, months): `.` and `,` are both the decimal separator
import { groupAmount } from '../i18n/amount.js'
import { formatNumber } from '../i18n/format.js'
import { locale } from '../i18n/locale.js'

const digitsOf = (text) => text.replace(/\D/g, '')

const CURRENCY = '(?:₫|đ|vnđ|vnd)?'
const WHOLE = new RegExp(`^${CURRENCY}\\s*(\\d+|[1-9]\\d{0,2}(?:([.,])\\d{3})(?:\\2\\d{3})*)(?:([.,])0{1,2})?\\s*${CURRENCY}$`, 'i')

// Digits of a pasted whole amount, or null when it is not clearly one. Thousands may be
// grouped in either language's way, and a fraction may only be zeros.
export function wholeDigits(text) {
  const [, amount, grouping, decimal] = WHOLE.exec(text.trim()) || []
  if (!amount || (grouping && grouping === decimal)) return null
  return digitsOf(amount)
}

// '6', '6,' or '6,125' with the active language's separator, or null when there is more
// than one separator or too many digits to be read exactly.
function decimalText(text, loc) {
  const [, whole, separator, fraction = ''] = /^(\d*)([.,]?)(\d*)$/.exec(text) || []
  if (whole === undefined || whole.length + fraction.length > 15) return null
  return separator ? whole + (loc === 'vi' ? ',' : '.') + fraction : whole
}

const KINDS = {
  whole: {
    pasted: wholeDigits,
    // Typed characters other than digits are dropped; the text is grouped again at once.
    join(left, right, loc) {
      const all = digitsOf(left + right)
      const kept = all.replace(/^0+(?=\d)/, '')
      return {
        text: groupAmount(kept, loc),
        before: Math.max(0, digitsOf(left).length - (all.length - kept.length)),
      }
    },
    parse: (text) => (digitsOf(text) ? Number(digitsOf(text)) : null),
    counted: /\d/,
    format: (value, loc) => formatNumber(value, { maximumFractionDigits: 0 }, loc),
  },
  decimal: {
    pasted: (text) => /^(\d+[.,]?\d*|[.,]\d+)\s*%?$/.exec(text.trim())?.[1] ?? null,
    join(left, right, loc) {
      const clean = (part) => part.replace(/[^\d.,]/g, '')
      const text = decimalText(clean(left) + clean(right), loc)
      return text === null ? null : { text, before: clean(left).length }
    },
    parse: (text) => (/\d/.test(text) ? Number(`0${text.replace(',', '.')}`) : null),
    counted: /[\d.,]/,
    format: (value, loc) => formatNumber(value, { useGrouping: false, maximumFractionDigits: 15 }, loc),
  },
}

export const numberText = (kind, value, loc = locale.value) =>
  (value == null ? '' : KINDS[kind].format(value, loc))

// The field after `inserted` was put between `before` and `after`: { text, value, caret },
// or null when it is refused. `pasted` text must be a clear amount by itself.
export function editNumber(kind, { before, inserted, after, pasted = false }, loc = locale.value) {
  const rules = KINDS[kind]
  const fragment = pasted ? rules.pasted(inserted) : inserted
  if (fragment === null) return null
  const result = rules.join(before + fragment, after, loc)
  if (!result) return null
  const { text } = result
  // After the same digits as before the text was grouped again.
  let caret = 0
  for (let left = result.before; left > 0 && caret < text.length; caret++) {
    if (rules.counted.test(text[caret])) left--
  }
  return { text, value: rules.parse(text), caret }
}

// The account field after a paste or drop: a text that does not fit leaves its own end,
// because the field asks for the last characters.
export function lastCharacters(before, inserted, after, max) {
  const text = inserted.trim()
  const whole = before + text + after
  return whole.length <= max ? whole : text.slice(-max)
}
