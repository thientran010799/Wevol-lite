<template>
  <Teleport to="body">
    <div
      v-if="modelValue"
      class="fixed inset-0 z-50 flex items-center justify-center p-4"
      style="background: rgba(0,0,0,0.4)"
      @click.self="cancel"
    >
      <div
        class="w-full max-w-lg rounded-2xl p-8 shadow-xl"
        style="background: var(--color-surface); border: 1px solid var(--color-border)"
      >
        <h2 class="text-lg font-bold mb-6" style="color: var(--color-text)">{{ t('tripForm.title') }}</h2>

        <!-- Name -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.name') }}</label>
          <input
            v-model="form.name"
            type="text"
            :placeholder="t('tripForm.namePlaceholder')"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none"
            :style="fieldStyle(focusedField === 'name')"
            @focus="focusedField = 'name'"
            @blur="focusedField = null"
          />
          <p v-if="errors.name" class="text-xs mt-1" style="color: #e07070">{{ t(errors.name) }}</p>
        </div>

        <!-- Start date + End date -->
        <div class="grid grid-cols-2 gap-4 mb-4">
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.startDate') }}</label>
            <input
              v-model="form.start_date"
              type="date"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'start_date')"
              @focus="focusedField = 'start_date'"
              @blur="focusedField = null"
            />
          </div>
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.endDate') }}</label>
            <input
              v-model="form.end_date"
              type="date"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'end_date')"
              @focus="focusedField = 'end_date'"
              @blur="focusedField = null"
            />
          </div>
        </div>

        <!-- Status -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-2" style="color: var(--color-text-muted)">{{ t('tripForm.status') }}</label>
          <div class="grid grid-cols-4 gap-2">
            <button
              v-for="(emoji, status) in statusEmoji"
              :key="status"
              class="flex flex-col items-center gap-1 py-2.5 rounded-xl text-xs font-medium transition cursor-pointer"
              :style="form.status === status ? statusActiveStyle : statusDefaultStyle"
              @click="form.status = status"
            >
              <span class="text-xl">{{ emoji }}</span>
              <span>{{ statusLabel(status) }}</span>
            </button>
          </div>
        </div>

        <!-- Budget + Currency -->
        <div class="grid grid-cols-2 gap-4 mb-4">
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.budget') }}</label>
            <div class="relative">
              <input
                type="text"
                inputmode="decimal"
                :value="budgetDisplay"
                placeholder="0"
                class="w-full rounded-xl px-4 py-2 text-sm outline-none"
                style="padding-right: 3.2rem"
                :style="fieldStyle(focusedField === 'budget')"
                @focus="focusedField = 'budget'; onBudgetFocus()"
                @input="onBudgetInput"
                @blur="focusedField = null; onBudgetBlur()"
              />
              <span class="absolute right-3 top-1/2 -translate-y-1/2 text-xs font-medium pointer-events-none"
                    style="color: var(--color-text-muted)">
                {{ form.currency }}
              </span>
            </div>
          </div>
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.currency') }}</label>
            <select
              v-model="form.currency"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'currency')"
              @focus="focusedField = 'currency'"
              @blur="focusedField = null"
            >
              <option v-for="code in CURRENCIES" :key="code" :value="code">{{ t('currency.' + code) }}</option>
            </select>
          </div>
        </div>

        <!-- Notes -->
        <div class="mb-6">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ t('tripForm.notes') }}</label>
          <textarea
            v-model="form.notes"
            rows="3"
            :placeholder="t('tripForm.notesPlaceholder')"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none resize-none"
            :style="fieldStyle(focusedField === 'notes')"
            @focus="focusedField = 'notes'"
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
            {{ t(saving ? 'common.saving' : 'tripForm.save') }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTripStore } from '@/stores/trip'
import { useAmountInput } from '@/composables/useAmountInput'
import { t } from '@/i18n'
import { statusLabel } from '@/i18n/tripText'
import dayjs from 'dayjs'

const props = defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue'])

const router = useRouter()
const tripStore = useTripStore()

const CURRENCIES = ['VND', 'USD', 'EUR', 'THB']
const statusEmoji = { planning: '📋', confirmed: '✅', ongoing: '🚀', done: '🏁' }

const statusActiveStyle = 'background: rgba(201,169,110,0.2); border: 1.5px solid var(--color-primary); color: var(--color-primary)'
const statusDefaultStyle = 'background: var(--color-bg); border: 1.5px solid var(--color-border); color: var(--color-text-muted)'

const defaultForm = () => ({
  name: '',
  start_date: dayjs().format('YYYY-MM-DD'),
  end_date: '',
  status: 'planning',
  budget: null,
  currency: 'VND',
  notes: '',
})

const form = reactive(defaultForm())
const errors = reactive({ name: '' }) // i18n key or ''
const saving = ref(false)
const focusedField = ref(null)

const fieldStyle = (focused) =>
  `background: var(--color-bg); border: 1px solid ${focused ? 'var(--color-primary)' : 'var(--color-border)'}; color: var(--color-text)`

const {
  display: budgetDisplay, onFocus: onBudgetFocus, onInput: onBudgetInput, onBlur: onBudgetBlur, reset: resetBudget,
} = useAmountInput({
  get: () => form.budget,
  set: (value) => { form.budget = value },
  currency: () => form.currency,
})

watch(() => props.modelValue, (val) => {
  if (val) {
    Object.assign(form, defaultForm())
    resetBudget()
    errors.name = ''
    focusedField.value = null
  }
})

function cancel() {
  emit('update:modelValue', false)
}

async function save() {
  errors.name = form.name.trim() ? '' : 'tripForm.nameRequired'
  if (errors.name) return

  saving.value = true
  try {
    const trip = await tripStore.create({
      name: form.name.trim(),
      start_date: form.start_date,
      end_date: form.end_date || null,
      status: form.status,
      budget: form.budget ?? null,
      currency: form.currency,
      notes: form.notes.trim() || null,
    })
    emit('update:modelValue', false)
    router.push(`/trips/${trip.id}`)
  } finally {
    saving.value = false
  }
}
</script>
