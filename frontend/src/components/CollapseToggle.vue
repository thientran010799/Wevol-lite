<template>
  <!-- 44px hit area; negative margins keep it from growing the header row -->
  <button
    type="button"
    class="w-11 h-11 -my-3.5 -ml-3.5 -mr-1.5 shrink-0 inline-flex items-center justify-center rounded-lg transition hover:opacity-70"
    style="color: var(--color-text-muted)"
    :aria-expanded="expanded"
    :aria-controls="controls"
    :aria-label="t(expanded ? 'common.collapse' : 'common.expand', { label })"
  >
    <svg
      xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24"
      fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"
      class="transition-transform"
      :class="{ '-rotate-90': !expanded }"
      aria-hidden="true"
    >
      <polyline points="6 9 12 15 18 9"/>
    </svg>
  </button>
</template>

<script setup>
import { t } from '@/i18n'

defineProps({
  expanded: { type: Boolean, required: true },
  controls: { type: String, required: true },   // id of the element being toggled
  label:    { type: String, required: true },   // already translated
})
</script>
