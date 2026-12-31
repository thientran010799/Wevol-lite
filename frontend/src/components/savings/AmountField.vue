<template>
  <FormField v-slot="{ field }" :label="label" :hint="hint" :error="refused ? { key: 'savings.invalid.unclear.' + kind } : error">
    <div class="flex items-center gap-2">
      <input
        v-bind="field"
        type="text"
        :inputmode="kind === 'whole' ? 'numeric' : 'decimal'"
        autocomplete="off"
        placeholder="0"
        :value="display"
        v-on="listeners"
      />
      <slot>
        <span class="shrink-0 text-xs font-medium" style="color: var(--color-text-muted)">{{ unit }}</span>
      </slot>
    </div>
  </FormField>
</template>

<script setup>
import { inject, onUnmounted, watch } from 'vue'
import { useAmountInput } from '@/composables/useAmountInput'
import { useNumberInput } from '@/composables/useNumberInput'
import FormField from './FormField.vue'

const props = defineProps({
  label: { type: String, required: true },
  hint:  { type: String, default: '' },
  error: { type: Object, default: null },
  unit:  { type: String, default: '₫' }, // or a control in the slot
  // whole: đồng. decimal: a rate or months, with either separator as the decimal one.
  // quantity: as in the rest of the app, the separators follow the language.
  kind:  { type: String, default: 'whole' },
})

const value = defineModel({ type: Number, default: null })
const access = { get: () => value.value, set: (typed) => { value.value = typed } }

function useQuantity() {
  const { display, onFocus, onInput, onBlur } = useAmountInput({ ...access, live: true })
  return { display, refused: false, listeners: { focus: onFocus, input: onInput, blur: onBlur } }
}

const { display, refused, listeners } = props.kind === 'quantity'
  ? useQuantity()
  : useNumberInput({ ...access, kind: props.kind })

// The dialog does not save while a field shows refused text: the value it still holds is
// not the one the user just entered.
const refusedFields = inject('refusedFields')
const self = {}
watch(() => props.kind !== 'quantity' && refused.value, (now) => {
  if (now) refusedFields.add(self)
  else refusedFields.delete(self)
}, { flush: 'sync' })
onUnmounted(() => refusedFields.delete(self))
</script>
