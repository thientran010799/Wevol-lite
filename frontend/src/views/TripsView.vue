<template>
  <div>
    <header class="mb-8 flex items-center justify-between">
      <div>
        <h1 class="text-3xl font-bold" style="color: var(--foreground)">{{ t('trips.title') }}</h1>
        <p class="text-sm" style="color: var(--muted-foreground)">{{ t('trips.subtitle') }}</p>
      </div>
      <div class="flex items-center gap-3">
        <div class="hidden md:block"><SearchBar /></div>
        <button
          class="flex items-center gap-1.5 px-4 py-2 rounded-lg text-sm font-medium text-white cursor-pointer"
          style="background: var(--gradient-primary); border: none"
          @click="showAdd = true"
        >
          <MapPin class="w-4 h-4" />
          <span class="hidden sm:inline">{{ t('trips.plan') }}</span>
          <span class="sm:hidden">{{ t('trips.new') }}</span>
        </button>
      </div>
    </header>

    <!-- Skeleton while loading -->
    <div v-if="tripStore.loading">
      <div class="skeleton rounded-2xl h-24 mb-6" />
      <div class="grid grid-cols-1 md:grid-cols-2 gap-4 md:gap-6">
        <div v-for="n in 4" :key="n" class="rounded-2xl p-5" style="background: var(--card)">
          <div class="flex items-start justify-between gap-2 mb-3">
            <div class="flex-1 flex flex-col gap-2">
              <div class="skeleton h-5 w-3/4" />
              <div class="skeleton h-4 w-1/3" />
            </div>
            <div class="skeleton h-6 w-20 rounded-full" />
          </div>
          <div class="skeleton h-32 rounded-xl" />
        </div>
      </div>
    </div>

    <!-- Loaded content -->
    <template v-else>
      <!-- Upcoming banner -->
      <div v-if="upcoming" class="rounded-2xl p-5 mb-6 flex items-center justify-between"
           style="background: var(--gradient-soft)">
        <div>
          <p class="text-xs uppercase tracking-widest mb-1" style="color: var(--muted-foreground)">{{ t('trips.next') }}</p>
          <p class="text-lg font-bold" style="color: var(--foreground)">{{ upcoming.name }}</p>
          <p class="text-xs mt-1" style="color: var(--muted-foreground)">{{ tripDates(upcoming) }}</p>
        </div>
        <router-link
          :to="`/trips/${upcoming.id}`"
          class="text-sm px-4 py-2 rounded-lg font-medium shrink-0"
          style="background: var(--gradient-primary); color: white; text-decoration: none"
        >
          {{ t('trips.view') }}
        </router-link>
      </div>

      <!-- Empty state -->
      <EmptyState
        v-if="!tripStore.trips.length"
        emoji="✈️"
        :message="t('trips.empty')"
      />

      <!-- Grid -->
      <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-4 md:gap-6">
        <router-link
          v-for="trip in tripStore.trips"
          :key="trip.id"
          :to="`/trips/${trip.id}`"
          class="rounded-2xl p-5 block border-2 border-transparent hover:border-[var(--pastel-blue)] hover:shadow-xl transition-all duration-300"
          style="background: var(--card); text-decoration: none"
        >
          <div class="flex items-start justify-between gap-2">
            <div class="min-w-0">
              <h3 class="text-base font-semibold truncate" style="color: var(--foreground)">{{ trip.name }}</h3>
              <p class="text-xs mt-0.5" style="color: var(--muted-foreground)">{{ tripDates(trip) }}</p>
            </div>
            <span
              class="text-xs px-2.5 py-0.5 rounded-full font-medium shrink-0"
              :style="`background: ${statusColor[trip.status]}40; color: ${statusColor[trip.status]}`"
            >
              {{ statusLabel(trip.status) }}
            </span>
          </div>
          <!-- Colored preview block -->
          <div
            class="h-32 rounded-xl mt-3 flex items-end p-3"
            :style="`background: ${statusColor[trip.status]}33`"
          >
            <p v-if="trip.raw_budget != null" class="text-xs font-medium" style="color: var(--pastel-pink-dark)">
              {{ formatMoney(trip.raw_budget, trip.currency) }}
            </p>
          </div>
          <!-- Preparation progress — omitted entirely when the trip has no checklist -->
          <div v-if="trip.checklist && trip.checklist.length" class="mt-3">
            <div class="flex items-center justify-between mb-1">
              <p class="text-xs" style="color: var(--muted-foreground)">
                {{ t('trips.prepared', { done: preparedCount(trip), total: trip.checklist.length }) }}
              </p>
            </div>
            <div class="rounded-full overflow-hidden" style="height: 4px; background: var(--border)">
              <div
                class="h-full rounded-full transition-all"
                :style="{ width: preparedPct(trip) + '%', background: 'var(--color-primary)' }"
              />
            </div>
          </div>
        </router-link>
      </div>
    </template>

    <AddTripDialog v-model="showAdd" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import dayjs from 'dayjs'
import { MapPin } from '@lucide/vue'
import { useTripStore } from '@/stores/trip'
import { t, formatMoney } from '@/i18n'
import { tripDates, statusLabel } from '@/i18n/tripText'
import SearchBar from '@/components/SearchBar.vue'
import AddTripDialog from '@/components/AddTripDialog.vue'
import EmptyState from '@/components/EmptyState.vue'

const tripStore = useTripStore()
const showAdd = ref(false)

onMounted(() => tripStore.fetchAll())

// Hex values used for the color+opacity badge/preview pattern (color + '40' = 25% bg, color + '33' = 20% bg).
// planning/done use palette tokens; confirmed/ongoing are status-only colors with no theme variable equivalent.
const statusColor = {
  planning:  '#a8d5e2', // --pastel-blue
  confirmed: '#a8e2b4', // soft green — no theme token
  ongoing:   '#f9c784', // soft amber — no theme token
  done:      '#c4c4c4', // neutral gray — no theme token
}

function preparedCount(trip) {
  return (trip.checklist || []).filter(i => i.is_done).length
}

function preparedPct(trip) {
  const total = (trip.checklist || []).length
  return total ? Math.round((preparedCount(trip) / total) * 100) : 0
}

const today = dayjs().format('YYYY-MM-DD')

const upcoming = computed(() =>
  tripStore.trips.find(t =>
    (t.status === 'planning' || t.status === 'confirmed') &&
    (!t.start_date || t.start_date >= today)
  )
)
</script>
