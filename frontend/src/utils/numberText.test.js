import { test } from 'node:test'
import assert from 'node:assert/strict'
import { lastCharacters, numberText, readNumber } from './numberText.js'
import { setLocale } from '../i18n/locale.js'

const inBoth = (check) => ['vi', 'en'].forEach((loc) => { setLocale(loc); check(loc) })

test('whole đồng: every clear way to write an amount, the same in both languages', () => {
  const amounts = {
    '8000000': 8000000, '8.000.000': 8000000, '8,000,000': 8000000, '8.000.000,00': 8000000, '8,000,000.00': 8000000,
    '8 000 000': 8000000, '8\u00a0000\u00a0000': 8000000, '8\u202f000\u202f000': 8000000, '8 000 000,00': 8000000,
    ' 8.000.000 ₫ ': 8000000, '8,000,000đ': 8000000, '8.000.000 VND': 8000000, 'vnd 8000': 8000, '₫8.000': 8000, '8.000.000\u00a0₫': 8000000,
    '12.500.000 VNĐ': 12500000, '8.000': 8000, '8,000': 8000, '8000,0': 8000, '8000000.00': 8000000, '8.000,00': 8000, '0': 0, '0,00': 0, '007': 7,
    '99.999.999.999.999': 99999999999999,
  }
  inBoth((loc) => {
    for (const [text, value] of Object.entries(amounts)) assert.equal(readNumber('whole', text), value, `${loc} ${text}`)
  })
})

test('whole đồng: anything else is not a number', () => {
  const unclear = ['500.00', '500,00', '500.0', '8.00', '10,00', '8.0', '00,00', '12.5', '12,5', '0,5', '-5', '-8.000.000', '+5', '(5)', '1e6', '8.00.000', '8.000.0', '8.000,000', '8,000.000', '8.000.00', '8.0000',
    '80000.000', '0.000', '1.234.567,89', '8 000 00', '8 000.000', '1 2', '1.000 2.000', '8.000,', '.', ',00', '.000', '₫', 'abc', '8tr', '8 triệu', '8%',
    '9999999999999999']
  inBoth((loc) => {
    for (const text of unclear) assert.ok(Number.isNaN(readNumber('whole', text)), `${loc} ${text}`)
  })
})

test('rate and months: either separator once', () => {
  inBoth((loc) => {
    for (const kind of ['rate', 'months']) {
      for (const text of ['6.5', '6,5', ' 6,5 ', '6,50']) assert.equal(readNumber(kind, text), 6.5, `${loc} ${text}`)
      for (const [text, value] of [['6.125', 6.125], ['6,125', 6.125], ['6', 6], ['6,', 6], [',5', 0.5], ['007', 7], ['100', 100]]) assert.equal(readNumber(kind, text), value, text)
      for (const text of ['6 5', '6.5.2', '6,5,2', '-5', '-6', '1,000.5', '1e6', 'abc', '.', '%', '6.1234567890123456']) {
        assert.ok(Number.isNaN(readNumber(kind, text)), `${loc} ${kind} ${text}`)
      }
    }
    assert.equal(readNumber('rate', '6,5%'), 6.5)
    assert.equal(readNumber('rate', '6.5 %'), 6.5)
    assert.ok(Number.isNaN(readNumber('months', '6%')))
  })
})

test('an empty field has no number', () => {
  for (const kind of ['whole', 'rate', 'months']) for (const text of ['', ' ', '\u00a0']) assert.equal(readNumber(kind, text), null)
})

test('a number is shown in the active language and read back unchanged', () => {
  assert.equal(numberText('whole', 8000000, 'vi'), '8.000.000')
  assert.equal(numberText('whole', 8000000, 'en'), '8,000,000')
  assert.equal(numberText('rate', 6.125, 'vi'), '6,125')
  assert.equal(numberText('rate', 5.55, 'en'), '5.55')
  assert.equal(numberText('whole', null), '')
  inBoth(() => {
    for (const value of [0, 1, 1000, 8000000, 99999999999999]) assert.equal(readNumber('whole', numberText('whole', value)), value)
    for (const value of [0.01, 5.55, 6, 6.125, 100, 1000]) assert.equal(readNumber('rate', numberText('rate', value)), value)
  })
})

test('account: a pasted number leaves its last characters, without spaces', () => {
  assert.equal(lastCharacters('', ' 123456789 \n', '', 4), '6789')
  assert.equal(lastCharacters('', '0123 4567 89', '', 4), '6789')
  assert.equal(lastCharacters('', '12', '', 4), '12')
  assert.equal(lastCharacters('1', '23', '4', 4), '1234')
  assert.equal(lastCharacters('1234', '9876543', '', 4), '6543')
})
