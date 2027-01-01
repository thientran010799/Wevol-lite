import { test } from 'node:test'
import assert from 'node:assert/strict'
import { createReplyOrder } from './replyOrder.js'

test('a single request is applied', () => {
  const order = createReplyOrder()
  const first = order.next()
  assert.equal(order.isOutdated(first), false)
})

test('replies in the order they were sent are all applied', () => {
  const order = createReplyOrder()
  const older = order.next()
  const newer = order.next()
  assert.equal(order.isOutdated(older), false)
  order.applied(older)
  assert.equal(order.isOutdated(newer), false)
})

test('a reply sent before the data shown is outdated', () => {
  const order = createReplyOrder()
  const older = order.next()
  const newer = order.next()
  order.applied(newer)
  assert.equal(order.isOutdated(older), true)
  assert.equal(order.isOutdated(order.next()), false)
})

test('a saved change outdates every request sent before its reply', () => {
  const order = createReplyOrder()
  const beforeChange = order.next()
  const duringChange = order.next()
  order.applied(order.next()) // numbered when its reply arrives
  assert.equal(order.isOutdated(beforeChange), true)
  assert.equal(order.isOutdated(duringChange), true)
})

test('a request that failed does not outdate an earlier one', () => {
  const order = createReplyOrder()
  const older = order.next()
  order.next() // never applied
  assert.equal(order.isOutdated(older), false)
})
