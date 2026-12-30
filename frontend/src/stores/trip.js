import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api/axios'
import { clearTripCollapse } from '@/composables/useTripCollapse'
import { DEFAULT_STOP_TYPE } from '@/constants/stopTypes'
import { appError, tList } from '@/i18n'

export const CHECKLIST_CATEGORIES = ['documents', 'packing', 'booking', 'money']

const MAX_CHECKLIST_TITLE = 255

// Converts an API checklist item (camelCase) → store shape (snake_case)
function normalizeChecklistItem(i) {
  return {
    id:       i.id,
    title:    i.title || '',
    category: i.category || null,
    is_done:  !!i.isDone,
  }
}

function normalizeChecklist(items) {
  return [...(items || [])]
    .sort((a, b) => (a.position ?? 0) - (b.position ?? 0))
    .map(normalizeChecklistItem)
}

// Converts API response (camelCase, flat stops[]) → store shape (snake_case, days[]).
// Raw data only: views format dates and amounts, so they follow the language.
function normalizeTrip(t) {
  const start_date = t.startDate || null
  const end_date   = t.endDate   || null
  const raw_budget = t.budget != null ? Number(t.budget) : null
  const currency   = t.currency || 'VND'

  const stopsByDay = {}
  for (const s of (t.stops || [])) {
    const dn = s.dayNumber
    if (!stopsByDay[dn]) stopsByDay[dn] = []
    stopsByDay[dn].push({
      id:       s.id,
      type:     s.placeType || DEFAULT_STOP_TYPE,
      place:    s.placeName || '',
      time:     s.time     || null,
      address:  s.address  || null,
      raw_cost: s.cost != null ? Number(s.cost) : null,
      currency: s.currency || currency,
    })
  }

  const days = Object.keys(stopsByDay)
    .map(Number)
    .sort((a, b) => a - b)
    .map(dn => ({
      number: dn,
      stops:  stopsByDay[dn],
    }))

  return {
    id: t.id,
    name: t.name,
    start_date,
    end_date,
    status:     t.status     || 'planning',
    raw_budget,
    currency,
    notes:      t.notes      || null,
    days,
    checklist:  normalizeChecklist(t.checklist),
  }
}

export const useTripStore = defineStore('trip', () => {
  const trips = ref([])
  const loading = ref(false)

  async function fetchAll() {
    loading.value = true
    try {
      const { data } = await api.get('/trips')
      trips.value = data.map(normalizeTrip)
    } catch {
      // keep empty on error
    } finally {
      loading.value = false
    }
  }

  function getById(id) {
    return trips.value.find(t => String(t.id) === String(id))
  }

  async function create(payload) {
    try {
      const { data } = await api.post('/trips', {
        name:      payload.name,
        startDate: payload.start_date || null,
        endDate:   payload.end_date   || null,
        status:    payload.status     || 'planning',
        budget:    payload.budget != null ? Number(payload.budget) : null,
        currency:  payload.currency   || 'VND',
        notes:     payload.notes      || null,
      })
      const normalized = normalizeTrip(data)
      trips.value.unshift(normalized)
      return normalized
    } catch {
      const trip = {
        id:         crypto.randomUUID(),
        name:       payload.name,
        start_date: payload.start_date || null,
        end_date:   payload.end_date   || null,
        status:     payload.status  || 'planning',
        raw_budget: payload.budget != null ? Number(payload.budget) : null,
        currency:   payload.currency || 'VND',
        notes:      payload.notes   || null,
        days:       [],
        checklist:  [],
      }
      trips.value.unshift(trip)
      return trip
    }
  }

  async function update(id, payload) {
    try {
      const { data } = await api.put(`/trips/${id}`, {
        name:      payload.name,
        startDate: payload.start_date || null,
        endDate:   payload.end_date   || null,
        status:    payload.status,
        budget:    payload.raw_budget != null ? Number(payload.raw_budget) : null,
        currency:  payload.currency,
        notes:     payload.notes || null,
      })
      // merge normalized response but preserve local days + checklist (untouched by this call)
      const normalized = normalizeTrip(data)
      const idx = trips.value.findIndex(t => String(t.id) === String(id))
      if (idx !== -1) {
        trips.value[idx] = {
          ...normalized,
          days:      trips.value[idx].days,
          checklist: trips.value[idx].checklist,
        }
      }
      return trips.value[idx]
    } catch {
      const fullUpdate = {
        name:       payload.name,
        start_date: payload.start_date,
        end_date:   payload.end_date,
        status:     payload.status,
        raw_budget: payload.raw_budget,
        currency:   payload.currency,
        notes:      payload.notes,
      }
      const idx = trips.value.findIndex(t => String(t.id) === String(id))
      if (idx !== -1) trips.value[idx] = { ...trips.value[idx], ...fullUpdate }
      return trips.value[idx]
    }
  }

  function addDay(tripId) {
    const trip = trips.value.find(t => String(t.id) === String(tripId))
    if (!trip) return
    const nextNumber = trip.days.length > 0
      ? Math.max(...trip.days.map(d => d.number)) + 1
      : 1
    trip.days.push({ number: nextNumber, stops: [] })
  }

  async function addStop(tripId, dayNumber, stop) {
    const tempId = crypto.randomUUID()
    const newStop = {
      id:       tempId,
      type:     stop.type     || DEFAULT_STOP_TYPE,
      place:    stop.place_name,
      time:     stop.time     || null,
      address:  stop.address  || null,
      raw_cost: stop.cost ? Number(stop.cost) : null,
      currency: stop.currency || 'VND',
    }
    const trip = trips.value.find(t => String(t.id) === String(tripId))
    if (trip) {
      const day = trip.days.find(d => d.number === dayNumber)
      if (day) day.stops.push(newStop)
    }
    try {
      const { data } = await api.post(`/trips/${tripId}/stops`, {
        dayNumber,
        time:      stop.time      || null,
        placeName: stop.place_name,
        placeType: stop.type      || DEFAULT_STOP_TYPE,
        address:   stop.address   || null,
        notes:     stop.notes     || null,
        cost:      stop.cost ? Number(stop.cost) : null,
        currency:  stop.currency  || 'VND',
      })
      // replace temp id with the real server-assigned id
      if (trip) {
        const day = trip.days.find(d => d.number === dayNumber)
        if (day) {
          const s = day.stops.find(s => s.id === tempId)
          if (s) s.id = data.id
        }
      }
    } catch {
      // local state already updated
    }
    return newStop
  }

  // `dayNumber` is the stop's current (source) day. `updated.day_number`, when it
  // differs, moves the stop to the end of that target day — both locally and via the
  // dayNumber sent to the backend.
  function updateStop(tripId, dayNumber, stopId, updated) {
    const trip = trips.value.find(t => String(t.id) === String(tripId))
    if (!trip) return
    const sourceDay = trip.days.find(d => d.number === dayNumber)
    if (!sourceDay) return
    const idx = sourceDay.stops.findIndex(s => String(s.id) === String(stopId))
    if (idx === -1) return

    const targetDayNumber = updated.day_number != null ? updated.day_number : dayNumber
    const newStop = {
      ...sourceDay.stops[idx],
      type:     updated.type,
      place:    updated.place_name,
      time:     updated.time    || null,
      address:  updated.address || null,
      raw_cost: updated.cost != null ? Number(updated.cost) : null,
      currency: updated.currency || 'VND',
    }

    if (targetDayNumber !== dayNumber) {
      const targetDay = trip.days.find(d => d.number === targetDayNumber)
      if (!targetDay) return
      sourceDay.stops.splice(idx, 1)
      targetDay.stops.push(newStop)
    } else {
      sourceDay.stops[idx] = newStop
    }

    api.put(`/trips/${tripId}/stops/${stopId}`, {
      dayNumber: targetDayNumber,
      time:      updated.time      || null,
      placeName: updated.place_name,
      placeType: updated.type      || DEFAULT_STOP_TYPE,
      address:   updated.address   || null,
      notes:     updated.notes     || null,
      cost:      updated.cost != null ? Number(updated.cost) : null,
      currency:  updated.currency  || 'VND',
    }).catch(() => {})
  }

  function removeStop(tripId, dayNumber, stopId) {
    const trip = trips.value.find(t => String(t.id) === String(tripId))
    if (!trip) return
    const day = trip.days.find(d => d.number === dayNumber)
    if (!day) return
    day.stops = day.stops.filter(s => String(s.id) !== String(stopId))
    api.delete(`/trips/${tripId}/stops/${stopId}`).catch(() => {})
  }

  function removeDay(tripId, dayNumber) {
    const trip = trips.value.find(t => String(t.id) === String(tripId))
    if (!trip) return
    trip.days = trip.days.filter(d => d.number !== dayNumber)
    trip.days.forEach((d, i) => { d.number = i + 1 })
    api.delete(`/trips/${tripId}/days/${dayNumber}`).catch(() => {})
  }

  // Persists the target day's order in a single request. `stopIds` is that day's
  // full ordered list — for a cross-day drag it includes the moved-in stop, and the
  // backend recompacts whichever day it left. `snapshot` is a pre-drag copy of every
  // day's stops (`[{ number, stops }]`); on failure all days are restored and the
  // error is thrown so the view can surface it.
  async function persistStopOrder(tripId, dayNumber, stopIds, snapshot) {
    const trip = findTrip(tripId)
    if (!trip) return
    try {
      await api.put(`/trips/${tripId}/stops/reorder`, { dayNumber, stopIds })
    } catch {
      if (snapshot) {
        for (const snap of snapshot) {
          const day = trip.days.find(d => d.number === snap.number)
          if (day) day.stops = snap.stops
        }
      }
      throw appError('errors.orderNotSaved')
    }
  }

  // ── Checklist ───────────────────────────────────────────────────────────────
  // Like persistStopOrder above, these revert their optimistic update and throw
  // on failure so the view can surface the error to the user.

  function findTrip(tripId) {
    return trips.value.find(t => String(t.id) === String(tripId))
  }

  function ensureChecklist(trip) {
    if (!Array.isArray(trip.checklist)) trip.checklist = []
    return trip.checklist
  }

  function validateTitle(title) {
    const clean = (title || '').trim()
    if (!clean) return null
    if (clean.length > MAX_CHECKLIST_TITLE) {
      throw appError('errors.tooLong', { max: MAX_CHECKLIST_TITLE })
    }
    return clean
  }

  async function fetchChecklist(tripId) {
    const trip = findTrip(tripId)
    if (!trip) return
    const { data } = await api.get(`/trips/${tripId}/checklist`)
    trip.checklist = normalizeChecklist(data)
  }

  async function addChecklistItem(tripId, title, category = null) {
    const trip = findTrip(tripId)
    if (!trip) return null
    const clean = validateTitle(title)
    if (!clean) return null

    const list = ensureChecklist(trip)
    const tempId = crypto.randomUUID()
    const optimistic = { id: tempId, title: clean, category: category || null, is_done: false }
    list.push(optimistic)

    try {
      const { data } = await api.post(`/trips/${tripId}/checklist`, {
        title:    clean,
        category: category || null,
      })
      const idx = list.findIndex(i => i.id === tempId)
      if (idx !== -1) list[idx] = normalizeChecklistItem(data)
      return list[idx] || optimistic
    } catch {
      trip.checklist = list.filter(i => i.id !== tempId)
      throw appError('errors.checklistAdd')
    }
  }

  // Adds the category's template items in the active language, in a single bulk request.
  async function seedChecklistTemplate(tripId, category) {
    const trip = findTrip(tripId)
    if (!trip || !CHECKLIST_CATEGORIES.includes(category)) return
    const titles = tList(`checklist.templates.${category}`)
    try {
      const { data } = await api.post(`/trips/${tripId}/checklist/bulk`, {
        items: titles.map(title => ({ title, category })),
      })
      ensureChecklist(trip).push(...normalizeChecklist(data))
    } catch {
      throw appError('errors.checklistAddMany')
    }
  }

  async function updateChecklistTitle(tripId, itemId, title) {
    const trip = findTrip(tripId)
    if (!trip) return
    const item = ensureChecklist(trip).find(i => String(i.id) === String(itemId))
    if (!item) return
    const clean = validateTitle(title)
    if (!clean || clean === item.title) return

    const previous = item.title
    item.title = clean
    try {
      await api.put(`/trips/${tripId}/checklist/${itemId}`, { title: clean })
    } catch {
      item.title = previous
      throw appError('errors.checklistRename')
    }
  }

  async function updateChecklistCategory(tripId, itemId, category) {
    const trip = findTrip(tripId)
    if (!trip) return
    const item = ensureChecklist(trip).find(i => String(i.id) === String(itemId))
    if (!item) return
    const next = category && CHECKLIST_CATEGORIES.includes(category) ? category : null
    if (next === item.category) return

    const previous = item.category
    item.category = next
    try {
      // The backend treats null as "leave unchanged" on partial updates, so an
      // empty string — not null — is what actually clears the category.
      await api.put(`/trips/${tripId}/checklist/${itemId}`, { category: next ?? '' })
    } catch {
      item.category = previous
      throw appError('errors.checklistTag')
    }
  }

  // Optimistic: flips immediately, reverts and throws if the persist fails.
  async function toggleChecklistItem(tripId, itemId) {
    const trip = findTrip(tripId)
    if (!trip) return
    const item = ensureChecklist(trip).find(i => String(i.id) === String(itemId))
    if (!item) return

    const previous = item.is_done
    item.is_done = !previous
    try {
      await api.put(`/trips/${tripId}/checklist/${itemId}`, { isDone: item.is_done })
    } catch {
      item.is_done = previous
      throw appError('errors.checklistToggle')
    }
  }

  async function removeChecklistItem(tripId, itemId) {
    const trip = findTrip(tripId)
    if (!trip) return
    const list = ensureChecklist(trip)
    const idx = list.findIndex(i => String(i.id) === String(itemId))
    if (idx === -1) return

    const [removed] = list.splice(idx, 1)
    try {
      await api.delete(`/trips/${tripId}/checklist/${itemId}`)
    } catch {
      list.splice(idx, 0, removed)
      throw appError('errors.checklistDelete')
    }
  }

  // `items` is the already-reordered array (vuedraggable mutates it in place).
  // `previous` is a snapshot taken before the drag, used to restore on failure.
  async function persistChecklistOrder(tripId, items, previous) {
    const trip = findTrip(tripId)
    if (!trip) return
    try {
      await api.put(`/trips/${tripId}/checklist/reorder`, {
        itemIds: items.map(i => i.id),
      })
    } catch {
      if (previous) trip.checklist = previous
      throw appError('errors.orderNotSaved')
    }
  }

  async function remove(id) {
    try {
      await api.delete(`/trips/${id}`)
    } catch {
      // proceed with local removal even if backend fails
    }
    trips.value = trips.value.filter(t => String(t.id) !== String(id))
    clearTripCollapse(id)
  }

  return {
    trips, loading, fetchAll, getById, create, update,
    addDay, addStop, updateStop, removeStop, removeDay, persistStopOrder, remove,
    fetchChecklist, addChecklistItem, seedChecklistTemplate, updateChecklistTitle,
    updateChecklistCategory, toggleChecklistItem, removeChecklistItem, persistChecklistOrder,
  }
})
