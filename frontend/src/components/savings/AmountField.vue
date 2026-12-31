<template>
  <FormField v-slot="{ field }" :label="label" :hint="hintText" :error="shownError">
    <div class="flex items-center gap-2">
      <input
        v-bind="field"
        type="text"
        :inputmode="kind === 'whole' ? 'numeric' : 'decimal'"
        autocomplete="off"
        placeholder="0"
        :value="input.display.value"
        @focus="input.onFocus"
        @beforeinput="input.onBeforeinput?.($event)"
        @input="input.onInput"
        @blur="input.onBlur"
      />
      <slot>
        <span class="shrink-0 text-xs font-medium" style="color: var(--color-text-muted)">{{ unit }}</span>
      </slot>
    </div>
  </FormField>
</template>

<script setup>
import { computed, inject, ref, watch } from 'vue'
import { useAmountInput } from '@/composables/useAmountInput'
import { useNumberInput } from '@/composables/useNumberInput'
import { formatVnd } from '@/i18n'
import FormField from './FormField.vue'

const props = defineProps({
  label: { type: String, required: true },
  hint:  { type: String, default: '' },
  error: { type: Object, default: null },
  unit:  { type: String, default: '₫' }, // or a control in the slot
  // whole (đồng), rate or months: see utils/numberText. quantity: as in the rest of the
  // app, the separators follow the language.
  kind:  { type: String, default: 'whole' },
})

const value = defineModel({ type: Number, default: null })
const access = { get: () => value.value, set: (typed) => { value.value = typed } }

// Set on leaving the field and on every attempt to save.
const checked = ref(false)
watch(inject('saveAttempts'), () => { checked.value = true })

const input = props.kind === 'quantity'
  ? useAmountInput({ ...access, live: true })
  : useNumberInput({ ...access, kind: props.kind, checked })

const EXAMPLES = { whole: 8000000, rate: 6.5, months: 6 }

const shownError = computed(() => {
  if (!input.unclear?.value) return props.error
  return checked.value
    ? { key: 'savings.invalid.unclear.' + props.kind, params: { example: EXAMPLES[props.kind] } }
    : null
})

// The amount as understood, always before saving. Its line stays when there is none, so
// the form does not move while typing; an error takes its place.
const hintText = computed(() => {
  if (props.kind !== 'whole') return props.hint
  const known = value.value != null && !input.unclear.value
  const reading = known ? `= ${formatVnd(value.value)}` : shownError.value ? '' : '\u00a0'
  return [reading, props.hint].filter(Boolean).join('\n')
})
</script>
