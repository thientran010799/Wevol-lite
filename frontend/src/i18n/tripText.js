// Text derived from a trip's raw data. The store keeps only dates, numbers and enum
// values, so these follow the language.
import dayjs from 'dayjs'
import { t, formatDateRange, formatDayMonth } from './index.js'

export function tripDates(trip) {
  return formatDateRange(trip.start_date, trip.end_date)
}

export function tripDuration(trip) {
  if (!trip.start_date || !trip.end_date) return ''
  return t('trip.days', { count: dayjs(trip.end_date).diff(dayjs(trip.start_date), 'day') + 1 })
}

export function dayDate(trip, dayNumber) {
  if (!trip.start_date) return ''
  return formatDayMonth(dayjs(trip.start_date).add(dayNumber - 1, 'day'))
}

export function dayTitle(trip, dayNumber) {
  const date = dayDate(trip, dayNumber)
  return date ? t('trip.dayWithDate', { n: dayNumber, date }) : t('trip.day', { n: dayNumber })
}

// Unknown values are shown as stored.
function enumLabel(area, value) {
  const key = `${area}.${value}`
  const label = t(key)
  return label === key ? value : label
}

export const statusLabel = (value) => enumLabel('status', value)
export const categoryLabel = (value) => enumLabel('category', value)
