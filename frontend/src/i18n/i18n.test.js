import { test } from 'node:test'
import assert from 'node:assert/strict'
import { pickLocale, locale, setLocale } from './locale.js'
import { createTranslator } from './translate.js'
import {
  formatNumber, formatMoney, formatVnd, formatPercent, formatDate, formatDayMonth, formatDateRange, formatDateTime,
} from './format.js'
import { sanitizeAmount, groupAmount, parseAmount, amountToText, formatAmountInput } from './amount.js'
import { appError, toMessage, t } from './index.js'
import { tripDates, tripDuration, dayDate, dayTitle, statusLabel, categoryLabel } from './tripText.js'
import en from './messages/en.js'
import vi from './messages/vi.js'

test('pickLocale: a valid stored value wins, otherwise the browser language', () => {
  assert.equal(pickLocale('en', 'vi-VN'), 'en')
  assert.equal(pickLocale('vi', 'en-US'), 'vi')
  for (const language of ['vi', 'vi-VN', 'vi_VN', 'VI']) assert.equal(pickLocale(null, language), 'vi')
  for (const language of ['en-US', 'fr-FR', 'vie', '', undefined, null]) assert.equal(pickLocale(null, language), 'en')
  assert.equal(pickLocale('xx', 'vi-VN'), 'vi')
  assert.equal(pickLocale('xx', 'en-US'), 'en')
})

test('setLocale switches without storage and ignores unknown values', () => {
  setLocale('vi')
  assert.equal(locale.value, 'vi')
  assert.equal(formatNumber(1500), '1.500')
  setLocale('xx')
  assert.equal(locale.value, 'vi')
  setLocale('en')
  assert.equal(formatNumber(1500), '1,500')
})

test('translator: params, plurals and fallback', () => {
  const messages = {
    en: { a: { hi: 'Hi {name}', days: { one: '{count} day', other: '{count} days' }, only: 'English', blank: 'Text', list: ['one', 'two', 'three'] } },
    vi: { a: { hi: 'Chào {name}', days: '{count} ngày', blank: '', list: ['một', undefined, 'ba'] } },
  }
  let loc = 'en'
  const { t, tList } = createTranslator(messages, () => loc)

  assert.equal(t('a.hi', { name: 'An' }), 'Hi An')
  assert.equal(t('a.days', { count: 0 }), '0 days')
  assert.equal(t('a.days', { count: 1 }), '1 day')
  assert.equal(t('a.days', { count: 2 }), '2 days')
  assert.equal(t('a.days', { count: 1536 }), '1,536 days')
  assert.equal(t('a.missing'), 'a.missing')
  assert.equal(t('a.constructor'), 'a.constructor')

  loc = 'vi'
  assert.equal(t('a.hi', { name: '$& {x}' }), 'Chào $& {x}')
  assert.equal(t('a.days', { count: 1 }), '1 ngày')
  assert.equal(t('a.days', { count: 1536 }), '1.536 ngày')
  assert.equal(t('a.only'), 'English')
  assert.equal(t('a.blank'), 'Text')
  assert.deepEqual(tList('a.list'), ['một', 'two', 'ba'])
  assert.deepEqual(tList('a.nothing'), [])
})

test('dates', () => {
  assert.equal(formatDate('2026-04-05', 'en'), 'Apr 5, 2026')
  assert.equal(formatDate('2026-04-05', 'vi'), '05/04/2026')
  assert.equal(formatDayMonth('2026-04-05', 'en'), 'Apr 5')
  assert.equal(formatDayMonth('2026-04-05', 'vi'), '05/04')
  assert.equal(formatDate(null, 'en'), '')
  assert.equal(formatDayMonth('', 'vi'), '')

  const ranges = [
    ['2026-05-10', '2026-05-14', 'May 10–14, 2026', '10/05 – 14/05/2026'],
    ['2026-05-28', '2026-06-02', 'May 28 – Jun 2, 2026', '28/05 – 02/06/2026'],
    ['2026-12-28', '2027-01-02', 'Dec 28 – Jan 2, 2027', '28/12/2026 – 02/01/2027'],
    ['2026-05-10', null, 'May 10, 2026', '10/05/2026'],
    [null, '2026-05-14', '', ''],
  ]
  for (const [start, end, en, vi] of ranges) {
    assert.equal(formatDateRange(start, end, 'en'), en)
    assert.equal(formatDateRange(start, end, 'vi'), vi)
  }
})

test('money', () => {
  assert.equal(formatMoney(1500000, 'VND', 'en'), '1,500,000 VND')
  assert.equal(formatMoney(1500000, 'VND', 'vi'), '1.500.000 VND')
  assert.equal(formatMoney(12.5, 'USD', 'vi'), '12,5 USD')
  assert.equal(formatMoney(0, null, 'en'), '0 VND')
})

test('đồng, percentages and gains', () => {
  // The space does not break, so the symbol stays with its amount.
  assert.equal(formatVnd(12500000, {}, 'vi'), '12.500.000\u00a0₫')
  assert.equal(formatVnd(12500000, {}, 'en'), '12,500,000\u00a0₫')
  assert.equal(formatVnd(99999999999999, {}, 'en'), '99,999,999,999,999\u00a0₫')
  assert.equal(formatVnd(2000000, { signed: true }, 'vi'), '+2.000.000\u00a0₫')
  assert.equal(formatVnd(-2000000, { signed: true }, 'vi'), '-2.000.000\u00a0₫')
  assert.equal(formatVnd(0, { signed: true }, 'vi'), '0\u00a0₫')
  assert.equal(formatPercent(29.58, {}, 'vi'), '29,58%')
  assert.equal(formatPercent(5, { signed: true }, 'en'), '+5%')
})

test('a moment is shown in Vietnam time on any device', () => {
  assert.equal(formatDateTime('2026-12-31T03:15:00Z', 'vi'), '31/12/2026 10:15')
  assert.equal(formatDateTime('2026-12-31T17:30:00.123456Z', 'en'), 'Jan 1, 2027 00:30')
  assert.equal(formatDateTime(null, 'en'), '')
})

test('parseAmount follows the typed rules of each language', () => {
  const cases = [
    // typed, vi, en
    ['1.500.000', 1500000, 1.5],
    ['1,500,000', 1.5, 1500000],
    ['12,5', 12.5, 125],
    ['12.5', 125, 12.5],
    ['12,', 12, 12],
    [',5', 0.5, 5],
    ['', null, null],
    [',', null, null],
    ['.', null, null],
    [null, null, null],
    ['-5', 5, 5],
    ['0', 0, 0],
  ]
  for (const [typed, vi, en] of cases) {
    assert.equal(parseAmount(typed, 'vi'), vi, `vi ${typed}`)
    assert.equal(parseAmount(typed, 'en'), en, `en ${typed}`)
  }
})

test('amount field text', () => {
  assert.equal(sanitizeAmount('1,234.567', 'en'), '1234.56')
  assert.equal(sanitizeAmount('1.234,567', 'vi'), '1234,56')
  assert.equal(sanitizeAmount('12,', 'vi'), '12,')
  assert.equal(groupAmount('1500000', 'en'), '1,500,000')
  assert.equal(groupAmount('1500000,5', 'vi'), '1.500.000,5')
  assert.equal(groupAmount('1.500.0000', 'vi'), '15.000.000')
  assert.equal(amountToText(12.5, 'vi'), '12,5')
  assert.equal(amountToText(1500000, 'vi'), '1500000')
  assert.equal(amountToText(null, 'vi'), '')
  assert.equal(formatAmountInput(1500000, 'VND', 'vi'), '1.500.000')
  assert.equal(formatAmountInput(1500000.5, 'VND', 'en'), '1,500,000.5')
  assert.equal(formatAmountInput(12.5, 'USD', 'vi'), '12,50')
  assert.equal(formatAmountInput(12.5, 'EUR', 'en'), '12.50')
  assert.equal(formatAmountInput(0, 'VND', 'en'), '0')
  assert.equal(formatAmountInput(null, 'USD', 'en'), '')
})

test('a stored amount survives field text and back', () => {
  for (const loc of ['en', 'vi']) {
    for (const value of [0, 0.5, 12.5, 12.34, 1500000, 9999999999.99]) {
      assert.equal(parseAmount(amountToText(value, loc), loc), value)
      assert.equal(parseAmount(groupAmount(amountToText(value, loc), loc), loc), value)
    }
  }
})

test('errors carry a key, unknown errors become the generic message', () => {
  assert.deepEqual(toMessage(appError('errors.tooLong', { max: 255 })), { key: 'errors.tooLong', params: { max: 255 } })
  assert.deepEqual(toMessage(new Error('raw backend text')), { key: 'errors.generic', params: {} })
  assert.deepEqual(toMessage(undefined), { key: 'errors.generic', params: {} })
})

// ['area.name', text] for every string, including list items and plural forms.
function flatten(node, prefix = '') {
  return Object.entries(node).flatMap(([key, value]) =>
    typeof value === 'string' ? [[prefix + key, value]] : flatten(value, `${prefix}${key}.`))
}

// A Vietnamese plural is one string; compare it with the English `other` form.
const comparable = (messages) => flatten(messages)
  .filter(([key]) => !key.endsWith('.one'))
  .map(([key, text]) => [/\{count\}/.test(text) ? key.replace(/\.other$/, '') : key, text])

const placeholders = (text) => (text.match(/\{\w+\}/g) || []).sort()

test('dictionaries: same keys in the same order, nothing empty, same placeholders', () => {
  const english = comparable(en)
  const vietnamese = new Map(comparable(vi))
  assert.deepEqual([...vietnamese.keys()], english.map(([key]) => key))
  for (const [key, text] of [...flatten(en), ...flatten(vi)]) assert.ok(text.trim(), `${key} is empty`)
  for (const [key, text] of english) {
    if (key === 'profile.saveFailed') continue // must never show backend text in Vietnamese
    assert.deepEqual(placeholders(vietnamese.get(key)), placeholders(text), key)
  }
  assert.deepEqual(placeholders(vi.profile.saveFailed), [])
})

test('trip texts follow the language', () => {
  const trip = { start_date: '2026-04-05', end_date: '2026-04-06' }
  setLocale('en')
  assert.equal(tripDates(trip), 'Apr 5–6, 2026')
  assert.equal(tripDuration(trip), '2 days')
  assert.equal(tripDuration({ ...trip, end_date: '2026-04-05' }), '1 day')
  assert.equal(tripDuration({ start_date: '2026-04-05', end_date: null }), '')
  assert.equal(dayDate(trip, 1), 'Apr 5')
  assert.equal(dayTitle(trip, 1), 'Day 1 — Apr 5')
  assert.equal(dayTitle({ start_date: null }, 2), 'Day 2')
  assert.equal(t('trip.stops', { count: 1 }), '1 stop')
  assert.equal(t('trip.stops', { count: 0 }), '0 stops')
  assert.equal(statusLabel('planning'), 'Planning')

  setLocale('vi')
  assert.equal(tripDates(trip), '05/04 – 06/04/2026')
  assert.equal(tripDuration(trip), '2 ngày')
  assert.equal(dayTitle(trip, 1), 'Ngày 1 — 05/04')
  assert.equal(statusLabel('planning'), 'Dự định')
  assert.equal(statusLabel('archived'), 'archived')
  assert.equal(categoryLabel('booking'), 'Đặt chỗ')
  assert.equal(categoryLabel('misc'), 'misc')
  setLocale('en')
})
