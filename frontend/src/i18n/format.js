// Dates, numbers and money in the active language. English matches Day.js and `en-US`
// output; never use toLocaleString() without a locale, it follows the browser instead.
import dayjs from 'dayjs'
import { locale } from './locale.js'

const INTL = { en: 'en-US', vi: 'vi-VN' }

export function formatNumber(value, options = {}, loc = locale.value) {
  return new Intl.NumberFormat(INTL[loc], options).format(Number(value))
}

export function formatMoney(value, currency, loc = locale.value) {
  return `${formatNumber(value, {}, loc)} ${currency || 'VND'}`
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
