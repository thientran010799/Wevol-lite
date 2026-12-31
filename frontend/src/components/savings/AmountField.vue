<template>
  <FormField v-slot="{ field }" :label="label" :hint="hint" :error="error">
    <div class="flex items-center gap-2">
      <input
        v-bind="field"
        type="text"
        :inputmode="decimal ? 'decimal' : 'numeric'"
        autocomplete="off"
        placeholder="0"
        :value="display"
        @focus="onFocus"
        @input="onInput"
        @blur="onBlur"
      />
      <slot>
        <span class="shrink-0 text-xs font-medium" style="color: var(--color-text-muted)">{{ unit }}</span>
      </slot>
    </div>
  </FormField>
</template>

<script setup>
import { useAmountInput } from '@/composables/useAmountInput'
import FormField from './FormField.vue'

defineProps({
  label:   { type: String, required: true },
  hint:    { type: String, default: '' },
  error:   { type: Object, default: null },
  unit:    { type: String, default: '₫' }, // or a control in the slot
  decimal: Boolean, // offers a decimal key on phones
})

const value = defineModel({ type: Number, default: null })

const { display, onFocus, onInput, onBlur } = useAmountInput({
  get: () => value.value,
  set: (typed) => { value.value = typed },
  live: true,
})
</script>
