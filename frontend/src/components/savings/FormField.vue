<template>
  <div>
    <label :for="id" class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">{{ label }}</label>
    <slot :field="field" />
    <p v-if="hint" :id="id + '-hint'" class="text-xs mt-1 whitespace-pre-line" style="color: var(--color-text-muted)">{{ hint }}</p>
    <p v-if="error" :id="id + '-error'" data-field-error class="text-xs mt-1" style="color: var(--destructive)">{{ t(error.key, error.params) }}</p>
  </div>
</template>

<script setup>
import { computed, useId } from 'vue'
import { t } from '@/i18n'

// Label, hint and error around one input. The input must take v-bind="field", which
// links all three to it.
const props = defineProps({
  label: { type: String, required: true },
  hint:  { type: String, default: '' },
  error: { type: Object, default: null }, // { key, params }
})

const id = useId()

const field = computed(() => ({
  id,
  'aria-invalid': props.error ? 'true' : undefined,
  'aria-describedby': [props.error && `${id}-error`, props.hint && `${id}-hint`].filter(Boolean).join(' ') || undefined,
}))
</script>

<style scoped>
:slotted(input), :slotted(select), :slotted(textarea) {
  width: 100%;
  min-width: 0;
  padding: 0.5rem 0.75rem;
  border: 1px solid var(--color-border);
  border-radius: 0.5rem;
  outline: none;
  background: var(--color-bg);
  color: var(--color-text);
  font-size: 0.875rem;
  line-height: 1.25rem;
}
:slotted(input:focus), :slotted(select:focus), :slotted(textarea:focus) {
  border-color: var(--color-primary);
}
</style>
