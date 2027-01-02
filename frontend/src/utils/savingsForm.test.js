import { test } from 'node:test'
import assert from 'node:assert/strict'
import { toChi, goldForm, saleForm, priceForm, depositForm, withdrawalForm, recordConflict } from './savingsForm.js'
import { GOLD_TYPES, GOLD_UNITS, INTEREST_PAYOUTS } from '../constants/savings.js'
import en from '../i18n/messages/en.js'
import vi from '../i18n/messages/vi.js'

const today = '2026-12-31'

test('lượng become chỉ without floating-point remainders', () => {
  assert.equal(toChi(2, 'LUONG'), 20)
  assert.equal(toChi(0.05, 'LUONG'), 0.5)
  assert.equal(toChi(1.13, 'LUONG'), 11.3)
  assert.equal(toChi(0.5, 'CHI'), 0.5)
  assert.equal(toChi(null, 'LUONG'), null)
  for (let hundredths = 1; hundredths <= 100_000; hundredths++) {
    assert.equal(toChi(hundredths / 100, 'LUONG'), Number(`${hundredths}e-1`))
  }
})

test('phân become chỉ without floating-point remainders', () => {
  assert.equal(toChi(5, 'PHAN'), 0.5)
  assert.equal(toChi(0.1, 'PHAN'), 0.01)
  assert.equal(toChi(0.7, 'PHAN'), 0.07)
  assert.equal(toChi(21, 'PHAN'), 2.1)
  assert.equal(toChi(1.25, 'PHAN'), 0.125) // too fine, and not rounded
  assert.equal(toChi(null, 'PHAN'), null)
})

test('types and units are listed in order', () => {
  assert.deepEqual(GOLD_TYPES, ['SJC_BAR', 'RING_9999', 'GOLD_24K', 'GOLD_23K', 'GOLD_18K', 'OTHER'])
  assert.deepEqual(GOLD_UNITS, ['PHAN', 'CHI', 'LUONG'])
})

const gold = (changes) => ({
  goldType: 'SJC_BAR', quantity: 2, unit: 'LUONG', buyPricePerChi: 8000000, buyDate: '2026-05-01', shop: '', note: ' ', ...changes,
})

test('gold: request body', () => {
  assert.deepEqual(goldForm.body(gold({ shop: ' ABC ' })), {
    goldType: 'SJC_BAR', quantityChi: 20, buyPricePerChi: 8000000, buyDate: '2026-05-01', shop: 'ABC', note: null,
  })
})

test('gold: phân', () => {
  const phan = (quantity) => gold({ quantity, unit: 'PHAN' })
  const check = (quantity) => goldForm.check(phan(quantity), { today, sellDate: null })
  assert.equal(goldForm.body(phan(5)).quantityChi, 0.5)
  // Every multiple of 0.1 phân up to 10,000, then the last ones below the limit.
  const exact = (tenths) => {
    assert.equal(toChi(tenths / 10, 'PHAN'), Number(`${tenths}e-2`))
    assert.deepEqual(check(tenths / 10), [])
  }
  for (let tenths = 1; tenths <= 100_000; tenths++) exact(tenths)
  for (let tenths = 9_990_000; tenths <= 9_999_999; tenths++) exact(tenths)
  for (const quantity of [null, 0, 0.05, 1.25, 1_000_000]) assert.deepEqual(check(quantity), ['quantityChi'])
})

test('gold: limits', () => {
  const check = (changes, sellDate = null) => goldForm.check(gold(changes), { today, sellDate })
  assert.deepEqual(check({}), [])
  assert.deepEqual(check({ quantity: 0.5, unit: 'CHI' }), [])
  assert.deepEqual(check({ quantity: 99999.99, unit: 'CHI' }), [])
  for (const quantity of [null, 0, 0.555, 100000]) assert.deepEqual(check({ quantity, unit: 'CHI' }), ['quantityChi'])
  assert.deepEqual(check({ quantity: 10000 }), ['quantityChi']) // 100,000 chỉ
  for (const buyPricePerChi of [null, 0, 0.5, 10000000000]) assert.deepEqual(check({ buyPricePerChi }), ['buyPricePerChi'])
  assert.deepEqual(check({ buyPricePerChi: 9999999999 }), [])
  for (const buyDate of ['', null, '2027-01-01', '0026-05-01', '1899-12-31']) assert.deepEqual(check({ buyDate }), ['buyDate'])
  assert.deepEqual(check({ buyDate: today }), [])
  assert.deepEqual(check({ buyDate: '2026-06-02' }, '2026-06-01'), ['buyDate'])
  assert.deepEqual(check({ buyDate: '2026-06-01' }, '2026-06-01'), [])
  assert.deepEqual(check({ shop: 'a'.repeat(256), note: 'a'.repeat(1001) }), ['shop', 'note'])
  assert.deepEqual(check({ quantity: null, buyPricePerChi: null, buyDate: '' }), ['quantityChi', 'buyPricePerChi', 'buyDate'])
})

test('sale: at most the quantity held, from the buy date to today', () => {
  const holding = { quantityChi: 5, buyDate: '2026-05-01' }
  const sale = (changes) => ({ quantity: 2, unit: 'CHI', sellPricePerChi: 9000000, sellDate: today, ...changes })
  const check = (changes) => saleForm.check(sale(changes), { today, holding })
  assert.deepEqual(check({}), [])
  assert.deepEqual(check({ quantity: 5, sellDate: '2026-05-01' }), [])
  assert.deepEqual(check({ quantity: 0.5, unit: 'LUONG' }), [])
  assert.deepEqual(check({ quantity: 5.01 }), ['quantityChi'])
  assert.deepEqual(check({ quantity: 1, unit: 'LUONG' }), ['quantityChi'])
  assert.deepEqual(check({ sellDate: '2026-04-30' }), ['sellDate'])
  assert.deepEqual(check({ sellDate: '2027-01-01' }), ['sellDate'])
  assert.deepEqual(check({ sellPricePerChi: 0 }), ['sellPricePerChi'])
  assert.deepEqual(saleForm.body(sale({ quantity: 0.2, unit: 'LUONG' })), { quantityChi: 2, sellDate: today, sellPricePerChi: 9000000 })
})

test('sale: phân', () => {
  const check = (quantity) => saleForm.check(
    { quantity, unit: 'PHAN', sellPricePerChi: 9000000, sellDate: today },
    { today, holding: { quantityChi: 2, buyDate: '2026-05-01' } },
  )
  assert.deepEqual(check(5), [])
  assert.deepEqual(check(20), [])
  assert.deepEqual(check(21), ['quantityChi'])
})

test('price', () => {
  assert.deepEqual(priceForm.check({ pricePerChi: 8400000 }), [])
  for (const pricePerChi of [null, 0, 1.5, 10000000000]) assert.deepEqual(priceForm.check({ pricePerChi }), ['pricePerChi'])
})

const deposit = (changes) => ({
  bankName: ' ABC Bank ', accountLast4: '', principal: 100000000, annualRate: 6, termMonths: 6,
  startDate: '2026-08-31', interestPayout: 'AT_MATURITY', note: '', ...changes,
})

test('deposit: limits and request body', () => {
  const check = (changes, withdrawnDate = null) => depositForm.check(deposit(changes), { withdrawnDate })
  assert.deepEqual(check({}), [])
  for (const bankName of ['', '  ', 'a'.repeat(256)]) assert.deepEqual(check({ bankName }), ['bankName'])
  assert.deepEqual(check({ accountLast4: '1234' }), [])
  assert.deepEqual(check({ accountLast4: '12345' }), ['accountLast4'])
  for (const principal of [null, 0, 1.5, 1000000000000]) assert.deepEqual(check({ principal }), ['principal'])
  assert.deepEqual(check({ principal: 999999999999 }), [])
  for (const annualRate of [null, 0, 100.01, 6.123]) assert.deepEqual(check({ annualRate }), ['annualRate'])
  for (const annualRate of [0.01, 5.55, 100]) assert.deepEqual(check({ annualRate }), [])
  for (const termMonths of [null, 0, 6.5, 121]) assert.deepEqual(check({ termMonths }), ['termMonths'])
  for (const termMonths of [1, 120]) assert.deepEqual(check({ termMonths }), [])
  for (const startDate of ['', '1899-12-31', '2101-01-01']) assert.deepEqual(check({ startDate }), ['startDate'])
  assert.deepEqual(check({ startDate: '2100-12-31' }), [])
  assert.deepEqual(check({ startDate: '2026-10-02' }, '2026-10-01'), ['startDate'])
  assert.deepEqual(depositForm.body(deposit()), {
    bankName: 'ABC Bank', accountLast4: null, principal: 100000000, annualRate: 6, termMonths: 6,
    startDate: '2026-08-31', interestPayout: 'AT_MATURITY', note: null,
  })
})

test('withdrawal: zero is a valid amount, an empty one is not', () => {
  const context = { today, deposit: { startDate: '2026-08-31' } }
  const check = (withdrawnDate, withdrawnAmount) => withdrawalForm.check({ withdrawnDate, withdrawnAmount }, context)
  assert.deepEqual(check(today, 0), [])
  assert.deepEqual(check('2026-08-31', 99999999999999), [])
  assert.deepEqual(check('2026-08-30', null), ['withdrawnDate', 'withdrawnAmount'])
  assert.deepEqual(check('2027-01-01', 100000000000000), ['withdrawnDate', 'withdrawnAmount'])
})

test('a form is stale when its record changed, not when a calculated value did', () => {
  const holding = { version: 1, status: 'HELD', currentValue: 1 }
  assert.equal(recordConflict(null, undefined), '')
  assert.equal(recordConflict(holding, { ...holding, currentValue: 2 }, ['HELD']), '')
  assert.equal(recordConflict(holding, { ...holding, version: 2 }, ['HELD']), 'changed')
  assert.equal(recordConflict(holding, { ...holding, version: 2, status: 'SOLD' }, ['HELD']), 'gone')
  assert.equal(recordConflict(holding, { ...holding, version: 2, status: 'SOLD' }), 'changed')
  assert.equal(recordConflict(holding, undefined), 'gone')

  const saved = { ...deposit(), status: 'ACTIVE', daysUntilMaturity: 1, withdrawnDate: null, withdrawnAmount: null }
  assert.equal(recordConflict(saved, { ...saved, status: 'MATURED', daysUntilMaturity: null }), '')
  assert.equal(recordConflict(saved, { ...saved, principal: 5 }), 'changed')
})

test('every value and every rejected field has a text in both languages', () => {
  const forms = [
    goldForm.messages({}), goldForm.messages({ sellDate: today }), saleForm.messages({ holding: { quantityChi: 5 } }),
    priceForm.messages(), depositForm.messages({}), depositForm.messages({ withdrawnDate: today }), withdrawalForm.messages(),
  ]
  const keys = forms.flatMap(messages => Object.values(messages).map(({ key }) => key.replace('savings.invalid.', '')))
  for (const { savings } of [en, vi]) {
    for (const key of keys) assert.ok(savings.invalid[key], key)
    for (const value of GOLD_TYPES) assert.ok(savings.goldType[value], value)
    for (const value of GOLD_UNITS) assert.ok(savings.unit[value], value)
    for (const value of INTEREST_PAYOUTS) assert.ok(savings.payout[value], value)
  }
  // Every field that can be sent has a text, so an API error on it can be shown.
  assert.deepEqual(Object.keys(goldForm.body(gold())).sort(), Object.keys(goldForm.messages({})).sort())
  assert.deepEqual(Object.keys(depositForm.body(deposit())).sort(), Object.keys(depositForm.messages({})).sort())
})
