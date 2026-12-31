import { test } from 'node:test'
import assert from 'node:assert/strict'
import { editNumber, lastCharacters, numberText, wholeDigits } from './numberText.js'

const paste = (kind, text, loc) => editNumber(kind, { before: '', inserted: text, after: '', pasted: true }, loc)
// Types one character after another at the end; a refused one changes nothing.
const type = (kind, keys, loc) => [...keys].reduce(
  (state, key) => editNumber(kind, { before: state.text, inserted: key, after: '' }, loc) || state, { text: '', value: null })

test('pasted whole amounts are read the same in both languages', () => {
  const accepted = {
    '8000000': 8000000, '8.000.000': 8000000, '8,000,000': 8000000, '8.000.000,00': 8000000, '8,000,000.00': 8000000,
    '8.000': 8000, '8,000': 8000, ' 8.000.000 ₫ ': 8000000, '8,000,000đ': 8000000, '8.000.000 VND': 8000000, 'vnd 8000': 8000,
    '₫8.000': 8000, '8.000.000\u00a0₫': 8000000, '8000,0': 8000, '8.00': 8, '0': 0, '0,00': 0, '999.999.999.999': 999999999999,
    '12.500.000 VNĐ': 12500000,
  }
  for (const loc of ['vi', 'en']) {
    for (const [text, value] of Object.entries(accepted)) assert.equal(paste('whole', text, loc)?.value, value, `${loc} ${text}`)
  }
  assert.equal(paste('whole', '8,000,000', 'vi').text, '8.000.000')
  assert.equal(paste('whole', '8.000.000,00', 'en').text, '8,000,000')
})

test('text that is not clearly a whole amount is refused', () => {
  for (const text of ['12.5', '12,5', '8.00.000', '8.000,000', '8.000.00', '8,000.000', '8.0000', '80000.000', '0.000', '-5', '-8.000.000',
    '(5)', '+5', '8.000.000,50', '8 000 000', '1 2', 'abc', '8tr', '8 triệu', '1e6', '', ' ', '₫', '.', ',00', '.000', '8\n9', '1.000 2.000', '8.000,']) {
    assert.equal(wholeDigits(text), null, JSON.stringify(text))
    for (const loc of ['vi', 'en']) assert.equal(paste('whole', text, loc), null, `${loc} ${JSON.stringify(text)}`)
  }
})

test('typing a whole amount: separators are never decimals', () => {
  for (const keys of ['8000000', '8.000.000', '8,000,000']) {
    assert.deepEqual([type('whole', keys, 'vi').text, type('whole', keys, 'vi').value], ['8.000.000', 8000000])
    assert.deepEqual([type('whole', keys, 'en').text, type('whole', keys, 'en').value], ['8,000,000', 8000000])
  }
  assert.equal(type('whole', '0', 'en').value, 0)
  assert.equal(type('whole', '007', 'en').text, '7')
})

test('whole amounts: caret and pasting into an existing value', () => {
  const edit = (before, inserted, after, pasted) => editNumber('whole', { before, inserted, after, pasted }, 'vi')
  assert.deepEqual(edit('8.', '5', '000.000'), { text: '85.000.000', value: 85000000, caret: 2 })
  assert.deepEqual(edit('1', '2', '.000'), { text: '12.000', value: 12000, caret: 2 })
  assert.deepEqual(edit('8', '', '000'), { text: '8.000', value: 8000, caret: 1 }) // the separator was deleted
  assert.deepEqual(edit('', '', '.000'), { text: '0', value: 0, caret: 0 })
  assert.deepEqual(edit('1.', '500', '000', true), { text: '1.500.000', value: 1500000, caret: 5 })
  assert.deepEqual(edit('1.', '5,000', '', true), { text: '15.000', value: 15000, caret: 6 })
  assert.equal(edit('1.', '5,5', '000', true), null)
  assert.deepEqual(edit('', '', ''), { text: '', value: null, caret: 0 })
})

test('rate: either separator is the decimal one, shown in the active language', () => {
  for (const text of ['6.5', '6,5', '6,5%', ' 6.5 % ']) {
    assert.deepEqual([paste('decimal', text, 'vi').text, paste('decimal', text, 'vi').value], ['6,5', 6.5])
    assert.deepEqual([paste('decimal', text, 'en').text, paste('decimal', text, 'en').value], ['6.5', 6.5])
  }
  for (const loc of ['vi', 'en']) {
    for (const keys of ['6.5', '6,5']) assert.equal(type('decimal', keys, loc).value, 6.5)
    for (const text of ['6.5.2', '6,5,2', '1.000,5', '1,000.5', 'abc', '-6', '', '.', '%', '6.1234567890123456']) assert.equal(paste('decimal', text, loc), null, text)
  }
  assert.equal(editNumber('decimal', { before: '6,5', inserted: '.', after: '' }, 'vi'), null)
  assert.equal(editNumber('decimal', { before: '6', inserted: '1,5', after: ',5', pasted: true }, 'vi'), null)
  assert.deepEqual(editNumber('decimal', { before: '6', inserted: '.', after: '' }, 'vi'), { text: '6,', value: 6, caret: 2 })
  assert.equal(paste('decimal', ',5', 'en').value, 0.5)
})

test('rate: more than 2 decimals stay visible instead of being cut', () => {
  assert.deepEqual([paste('decimal', '6.125', 'vi').text, paste('decimal', '6.125', 'vi').value], ['6,125', 6.125])
  assert.equal(numberText('decimal', 6.125, 'vi'), '6,125')
  assert.equal(numberText('decimal', 5.55, 'en'), '5.55')
})

test('stored values survive the field in both languages', () => {
  for (const loc of ['vi', 'en']) {
    for (const value of [0, 1, 8000000, 99999999999999]) assert.equal(paste('whole', numberText('whole', value, loc), loc).value, value)
    for (const value of [0.01, 6, 5.55, 100]) assert.equal(paste('decimal', numberText('decimal', value, loc), loc).value, value)
  }
  assert.equal(numberText('whole', null, 'vi'), '')
})

test('account: a pasted number leaves its last characters', () => {
  assert.equal(lastCharacters('', ' 123456789 \n', '', 4), '6789')
  assert.equal(lastCharacters('', '12', '', 4), '12')
  assert.equal(lastCharacters('1', '23', '4', 4), '1234')
  assert.equal(lastCharacters('1234', '9876543', '', 4), '6543')
  assert.equal(lastCharacters('12', '', '34', 4), '1234')
})
