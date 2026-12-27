import { computed, ref, watch } from 'vue'

// Which sections of a trip's detail page are collapsed. A per-device view
// preference, so it lives in localStorage (one key per trip), not the backend.
const storageKey = (tripId) => `wevol.tripCollapse.${tripId}`

// Storage can be blocked or hold garbage — anything unusable means "all expanded".
function read(tripId) {
  let saved = null
  try {
    saved = JSON.parse(localStorage.getItem(storageKey(tripId)))
  } catch { /* fall through to defaults */ }
  return {
    days:      Array.isArray(saved?.days) ? saved.days.filter(Number.isInteger) : [],
    budget:    saved?.budget === true,
    checklist: saved?.checklist === true,
  }
}

function write(tripId, state) {
  try {
    if (state.days.length || state.budget || state.checklist) {
      localStorage.setItem(storageKey(tripId), JSON.stringify(state))
    } else {
      localStorage.removeItem(storageKey(tripId))
    }
  } catch { /* the preference just won't survive a reload */ }
}

export function clearTripCollapse(tripId) {
  try {
    localStorage.removeItem(storageKey(tripId))
  } catch { /* best effort */ }
}

// `getTripId` / `getTrip` are getters; the trip may be undefined until it loads.
export function useTripCollapse(getTripId, getTrip) {
  const state = ref(read(getTripId()))
  const dayNumbers = computed(() => getTrip()?.days.map(d => d.number))

  function update(patch) {
    state.value = { ...state.value, ...patch }
    write(getTripId(), state.value)
  }

  // Reload on trip change, and drop days that no longer exist so that a day added
  // later under the same number starts expanded.
  watch([getTripId, () => dayNumbers.value?.join()], ([id], [previousId]) => {
    if (id !== previousId) state.value = read(id)
    if (!dayNumbers.value) return
    const days = state.value.days.filter(n => dayNumbers.value.includes(n))
    if (days.length !== state.value.days.length) update({ days })
  }, { immediate: true })

  const isDayCollapsed = (number) => state.value.days.includes(number)
  const anyDayExpanded = computed(() => (dayNumbers.value || []).some(n => !isDayCollapsed(n)))

  function toggleDay(number) {
    update({
      days: isDayCollapsed(number)
        ? state.value.days.filter(n => n !== number)
        : [...state.value.days, number],
    })
  }

  function toggleAllDays() {
    update({ days: anyDayExpanded.value ? [...dayNumbers.value] : [] })
  }

  // Call before the store removes the day: it renumbers the remaining days 1..n,
  // and each one has to keep its own collapsed state.
  function forgetDay(number) {
    const days = (dayNumbers.value || [])
      .filter(n => n !== number)
      .flatMap((n, i) => (isDayCollapsed(n) ? [i + 1] : []))
    update({ days })
  }

  return {
    budgetCollapsed:    computed(() => state.value.budget),
    checklistCollapsed: computed(() => state.value.checklist),
    toggleBudget:       () => update({ budget: !state.value.budget }),
    toggleChecklist:    () => update({ checklist: !state.value.checklist }),
    isDayCollapsed, anyDayExpanded, toggleDay, toggleAllDays, forgetDay,
  }
}
