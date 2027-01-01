// Dates, numbers and money in the active language. English matches Day.js and `en-US`
// output; never use toLocaleString() without a locale, it follows the browser instead.
import dayjs from 'dayjs'
import utc from 'dayjs/plugin/utc.js'
import { locale } from './locale.js'

dayjs.extend(utc)

const VIETNAM_OFFSET = 7 * 60 // minutes; Vietnam has no daylight saving time

const INTL = { en: 'en-US', vi: 'vi-VN' }

export function formatNumber(value, options = {}, loc = locale.value) {
  return new Intl.NumberFormat(INTL[loc], options).format(Number(value))
}

export function formatMoney(value, currency, loc = locale.value) {
  return `${formatNumber(value, {}, loc)} ${currency || 'VND'}`
}

const signOption = (signed) => (signed ? { signDisplay: 'exceptZero' } : {})

// Whole đồng with the symbol. `signed` adds a plus sign to gains.
export function formatVnd(value, { signed = false } = {}, loc = locale.value) {
  const amount = formatNumber(value, { maximumFractionDigits: 0, ...signOption(signed) }, loc)
  return `${amount}\u00a0₫`
}

export function formatPercent(value, { signed = false } = {}, loc = locale.value) {
  return `${formatNumber(value, { maximumFractionDigits: 2, ...signOption(signed) }, loc)}%`
}

export function formatDate(date, loc = locale.value) {
  if (!date) return ''
  return dayjs(date).format(loc === 'vi' ? 'DD/MM/YYYY' : 'MMM D, YYYY')
}

export function formatDayMonth(date, loc = locale.value) {
  if (!date) return ''
  return dayjs(date).format(loc === 'vi' ? 'DD/MM' : 'MMM D')
}

export function formatDateRange(start, end, loc = locale.value) {
  if (!start) return ''
  if (!end) return formatDate(start, loc)
  const s = dayjs(start)
  const e = dayjs(end)
  const sameYear = s.year() === e.year()
  if (loc === 'vi') {
    return `${sameYear ? formatDayMonth(s, loc) : formatDate(s, loc)} – ${formatDate(e, loc)}`
  }
  return sameYear && s.month() === e.month()
    ? `${formatDayMonth(s, loc)}–${e.format('D, YYYY')}`
    : `${formatDayMonth(s, loc)} – ${formatDate(e, loc)}`
}

// A moment in time, always shown in Vietnam time whatever the device's zone.
export function formatDateTime(value, loc = locale.value) {
  if (!value) return ''
  return dayjs.utc(value).utcOffset(VIETNAM_OFFSET)
    .format(loc === 'vi' ? 'DD/MM/YYYY HH:mm' : 'MMM D, YYYY HH:mm')
}
