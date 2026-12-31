<template>
  <Teleport to="body">
    <div
      v-if="modelValue"
      class="fixed inset-0 z-50 flex items-center justify-center p-4"
      style="background: rgba(0,0,0,0.4)"
      @click.self="cancel"
    >
      <div
        class="w-full max-w-md rounded-2xl p-6 sm:p-8 shadow-xl"
        style="background: var(--color-surface); border: 1px solid var(--color-border)"
      >
        <h2 class="text-lg font-bold mb-6" style="color: var(--color-text)">
          {{ t(isEditMode ? 'stop.editTitle' : 'stop.addTitle') }}
        </h2>

        <!-- Type selector -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-2" style="color: var(--color-text-muted)">{{ t('stop.type') }}</label>
          <div class="grid grid-cols-5 gap-1.5">
            <button
              v-for="type in STOP_TYPES"
              :key="type.value"
              type="button"
              class="flex flex-col items-center gap-1 min-w-0 px-0.5 py-2 rounded-xl text-[11px] font-medium transition cursor-pointer"
              :style="form.type === type.value ? typeActiveStyle : typeDefaultStyle"
              @click="form.type = type.value"
            >
              <span class="text-lg leading-none">{{ type.icon }}</span>
              <!-- Vietnamese labels wrap instead of being cut off on narrow screens -->
              <span class="w-full text-center" :class="locale === 'vi' ? 'line-clamp-2 leading-tight' : 'truncate'">{{ t('stopType.' + type.value) }}</span>
            </button>
          </div>
        </div>

        <!-- Day (edit mode only — move a stop to another day) -->
        <div v-if="isEditMode && dayOptions.length" class="mb-4">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('stop.day') }}</label>
          <select
            v-model.number="form.day_number"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none"
            :style="fieldStyle(focusedField === 'day_number')"
            @focus="focusedField = 'day_number'"
            @blur="focusedField = null"
          >
            <option v-for="opt in dayOptions" :key="opt.number" :value="opt.number">{{ opt.label }}</option>
          </select>
        </div>

        <!-- Place name -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('stop.place') }}</label>
          <input
            v-model="form.place_name"
            type="text"
            :placeholder="t('stop.placePlaceholder')"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none"
            :style="fieldStyle(focusedField === 'place_name')"
            @focus="focusedField = 'place_name'"
            @blur="focusedField = null"
          />
          <p v-if="errors.place_name" class="text-xs mt-1" style="color: #e07070">{{ t(errors.place_name) }}</p>
        </div>

        <!-- Time + Cost -->
        <div class="grid grid-cols-2 gap-4 mb-4">
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('stop.time') }}</label>
            <input
              v-model="form.time"
              type="time"
              class="w-full rounded-lg px-3 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'time')"
              @focus="focusedField = 'time'"
              @blur="focusedField = null"
            />
          </div>
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('stop.cost') }}</label>
            <input
              :value="costDisplay"
              type="text"
              inputmode="decimal"
              placeholder="0"
              class="w-full rounded-lg px-3 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'cost')"
              @input="onCostInput"
              @focus="focusedField = 'cost'; onCostFocus()"
              @blur="focusedField = null; onCostBlur()"
            />
          </div>
        </div>

        <!-- Address -->
        <div class="mb-6">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('stop.address') }}</label>
          <input
            v-model="form.address"
            type="text"
            :placeholder="t('common.optional')"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none"
            :style="fieldStyle(focusedField === 'address')"
            @focus="focusedField = 'address'"
            @blur="focusedField = null"
          />
        </div>

        <!-- Actions -->
        <div class="flex justify-end gap-3">
          <button
            class="px-5 py-2 rounded-lg text-sm font-medium transition"
            style="color: var(--color-text-muted); background: var(--color-bg); border: 1px solid var(--color-border)"
            @click="cancel"
          >
            {{ t('common.cancel') }}
          </button>
          <button
            class="px-5 py-2 rounded-lg text-sm font-medium text-white transition"
            :style="saving ? 'background: var(--color-primary-dark); opacity: 0.7' : 'background: var(--color-primary)'"
            :disabled="saving"
            @click="save"
          >
            {{ t(saving ? 'common.saving' : isEditMode ? 'common.saveChanges' : 'stop.add') }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useTripStore } from '@/stores/trip'
import { useAmountInput } from '@/composables/useAmountInput'
import { t, locale } from '@/i18n'
import { dayTitle } from '@/i18n/tripText'
import { STOP_TYPES, DEFAULT_STOP_TYPE, getStopType } from '@/constants/stopTypes'

const props = defineProps({
  modelValue: Boolean,
  tripId: { type: String, required: true },
  dayNumber: { type: Number, required: true },
  stopId: { type: String, default: null },
  initialStop: { type: Object, default: null },
})
const emit = defineEmits(['update:modelValue'])

const tripStore = useTripStore()

const isEditMode = computed(() => !!props.stopId)

// Edit mode only: lets a stop be moved to another day without drag.
const dayOptions = computed(() => {
  const trip = tripStore.getById(props.tripId)
  return (trip?.days || []).map(d => ({
    number: d.number,
    label:  dayTitle(trip, d.number),
  }))
})

const typeActiveStyle = 'background: rgba(201,169,110,0.2); border: 1.5px solid var(--color-primary); color: var(--color-primary)'
const typeDefaultStyle = 'background: var(--color-bg); border: 1.5px solid var(--color-border); color: var(--color-text-muted)'
const fieldStyle = (focused) =>
  `background: var(--color-bg); border: 1px solid ${focused ? 'var(--color-primary)' : 'var(--color-border)'}; color: var(--color-text)`

const defaultForm = () => ({
  type: DEFAULT_STOP_TYPE,
  place_name: '',
  time: '',
  cost: null, // number, see useAmountInput
  currency: 'VND',
  address: '',
  day_number: props.dayNumber,
})

const form = reactive(defaultForm())
const errors = reactive({ place_name: '' }) // i18n key or ''
const saving = ref(false)
const focusedField = ref(null)

const {
  display: costDisplay, onFocus: onCostFocus, onInput: onCostInput, onBlur: onCostBlur, reset: resetCost,
} = useAmountInput({
  get: () => form.cost,
  set: (value) => { form.cost = value },
  live: true,
})

// immediate: the edit dialog is mounted already open, so the first open is not a change.
watch(() => props.modelValue, (val) => {
  if (val) {
    if (props.initialStop) {
      form.type       = getStopType(props.initialStop.type).value
      form.place_name = props.initialStop.place    || ''
      form.time       = props.initialStop.time     || ''
      form.cost       = props.initialStop.raw_cost ?? null
      form.currency   = props.initialStop.currency || 'VND'
      form.address    = props.initialStop.address  || ''
      form.day_number = props.dayNumber
    } else {
      Object.assign(form, defaultForm())
    }
    resetCost()
    errors.place_name = ''
    focusedField.value = null
  }
}, { immediate: true })

function cancel() {
  emit('update:modelValue', false)
}

async function save() {
  errors.place_name = form.place_name.trim() ? '' : 'stop.placeRequired'
  if (errors.place_name) return

  const payload = {
    type:       form.type,
    place_name: form.place_name.trim(),
    time:       form.time || null,
    cost:       form.cost,
    currency:   form.currency,
    address:    form.address.trim() || null,
    day_number: form.day_number,
  }

  saving.value = true
  try {
    if (isEditMode.value) {
      tripStore.updateStop(props.tripId, props.dayNumber, props.stopId, payload)
    } else {
      await tripStore.addStop(props.tripId, props.dayNumber, payload)
    }
    emit('update:modelValue', false)
  } finally {
    saving.value = false
  }
}
</script>
