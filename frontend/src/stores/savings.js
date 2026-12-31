import { defineStore } from 'pinia'
import { ref } from 'vue'
import * as api from '@/api/savings'
import { appError } from '@/i18n'
import { createReplyOrder } from '@/utils/replyOrder'

// The server does all calculation and answers every request with the whole overview, so
// a success replaces it and a failure leaves it as it was. Nothing is updated ahead of
// the reply.
export const useSavingsStore = defineStore('savings', () => {
  const overview  = ref(null)  // last overview received, null until the first load
  const loading   = ref(false)
  const loadError = ref(false)
  const pending   = ref(false) // a change is on its way: only one at a time

  const order = createReplyOrder()

  // Returns whether the data is at least as new as this request.
  async function load() {
    const request = order.next()
    try {
      const data = await api.getOverview()
      if (!order.isOutdated(request)) {
        overview.value = data
        order.applied(request)
      }
      loadError.value = false
      return true
    } catch {
      return order.isOutdated(request) // newer data has arrived meanwhile
    }
  }

  async function fetchOverview() {
    loading.value = true
    loadError.value = false
    loadError.value = !(await load())
    loading.value = false
  }

  // Throws an appError; `fields` lists the names the API rejected. Any failure except a
  // 400 reloads once, because a change whose reply was lost may have been saved.
  async function change(request) {
    if (pending.value) throw appError('errors.generic')
    pending.value = true
    try {
      overview.value = await request()
      order.applied(order.next()) // newer than any load sent before this reply
      loadError.value = false
    } catch (e) {
      const status = e.response?.status
      if (status === 400) {
        throw Object.assign(appError('savings.errors.invalid'), {
          fields: Object.keys(e.response.data?.errors || {}),
        })
      }
      const reloaded = await load()
      if (status === 409) throw appError(reloaded ? 'savings.errors.changed' : 'savings.errors.changedNotReloaded')
      if (status === 404 && reloaded) throw appError('savings.errors.gone')
      throw appError(reloaded ? 'savings.errors.unconfirmed' : 'savings.errors.failed')
    } finally {
      pending.value = false
    }
  }

  // Without an id a save adds a record. `version` is the one the form was filled from.
  const saveGold = (body, holding) => change(() => (holding
    ? api.updateGold(holding.id, { ...body, version: holding.version })
    : api.createGold(body)))
  const sellGold = (body, holding) => change(() => api.sellGold(holding.id, { ...body, version: holding.version }))
  const revertGold = (id) => change(() => api.revertGold(id))
  const removeGold = (id) => change(() => api.deleteGold(id))
  const saveGoldPrice = (goldType, body) => change(() => api.updateGoldPrice(goldType, body))

  const saveDeposit = (body, deposit) => change(() => (deposit
    ? api.updateDeposit(deposit.id, body)
    : api.createDeposit(body)))
  const withdrawDeposit = (body, deposit) => change(() => api.withdrawDeposit(deposit.id, body))
  const undoWithdrawDeposit = (id) => change(() => api.undoWithdrawDeposit(id))
  const removeDeposit = (id) => change(() => api.deleteDeposit(id))

  return {
    overview, loading, loadError, pending, fetchOverview,
    saveGold, sellGold, revertGold, removeGold, saveGoldPrice,
    saveDeposit, withdrawDeposit, undoWithdrawDeposit, removeDeposit,
  }
})
