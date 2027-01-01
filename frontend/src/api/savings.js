import api from '@/api/axios'

// Every request answers with the whole savings overview.
const overview = (request) => request.then(({ data }) => {
  // An address that is not the API can answer 200 with the app's own HTML page.
  if (!data?.summary) throw new Error('Not a savings overview')
  return data
})

export const getOverview = () => overview(api.get('/savings'))

export const createGold = (body) => overview(api.post('/savings/gold', body))
export const updateGold = (id, body) => overview(api.put(`/savings/gold/${id}`, body))
export const deleteGold = (id) => overview(api.delete(`/savings/gold/${id}`))
export const sellGold = (id, body) => overview(api.post(`/savings/gold/${id}/sell`, body))
export const revertGold = (id) => overview(api.post(`/savings/gold/${id}/revert`))
export const updateGoldPrice = (goldType, body) => overview(api.put(`/savings/gold-prices/${goldType}`, body))

export const createDeposit = (body) => overview(api.post('/savings/deposits', body))
export const updateDeposit = (id, body) => overview(api.put(`/savings/deposits/${id}`, body))
export const deleteDeposit = (id) => overview(api.delete(`/savings/deposits/${id}`))
export const withdrawDeposit = (id, body) => overview(api.post(`/savings/deposits/${id}/withdraw`, body))
export const undoWithdrawDeposit = (id) => overview(api.post(`/savings/deposits/${id}/undo-withdraw`))
