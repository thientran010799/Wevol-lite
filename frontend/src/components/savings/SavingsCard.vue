<template>
  <article class="rounded-2xl p-5 flex flex-col gap-3 min-w-0" style="background: var(--card); border: 1px solid var(--border)">
    <div class="flex items-start justify-between gap-3">
      <div class="min-w-0">
        <h3 class="text-base font-semibold [overflow-wrap:anywhere]" style="color: var(--foreground)">{{ title }}</h3>
        <p v-if="subtitle" class="text-sm" style="color: var(--muted-foreground)">{{ subtitle }}</p>
      </div>
      <span class="text-xs px-2.5 py-0.5 rounded-full font-medium shrink-0" :style="STATUS_STYLE[status]">
        {{ t('savings.status.' + status) }}
      </span>
    </div>

    <p v-if="highlight" data-highlight class="px-3 py-2 rounded-lg text-sm font-semibold text-amber-800 bg-amber-50 border border-amber-200">
      {{ highlight }}
    </p>

    <!-- Values wrap anywhere: the largest amounts are wider than a phone. -->
    <dl class="space-y-1.5 text-sm">
      <div v-for="row in rows" :key="row.label" class="flex justify-between gap-4">
        <dt class="shrink-0 max-w-[50%]" style="color: var(--muted-foreground)">{{ row.label }}</dt>
        <dd class="min-w-0 text-right font-medium [overflow-wrap:anywhere]" :style="{ color: row.color || 'var(--foreground)' }">{{ row.value }}</dd>
      </div>
    </dl>

    <p v-if="note" class="text-sm whitespace-pre-line [overflow-wrap:anywhere]" style="color: var(--muted-foreground)">{{ note }}</p>

    <div class="mt-auto pt-1 flex flex-wrap gap-2">
      <button
        v-for="action in actions"
        :key="action.label"
        class="px-3 py-1.5 rounded-lg text-sm font-medium cursor-pointer disabled:opacity-50"
        :style="{
          background: action.primary ? 'var(--pastel-blue-light)' : 'transparent',
          color: action.danger ? 'var(--destructive)' : 'var(--foreground)',
          border: '1px solid ' + (action.primary ? 'transparent' : 'var(--border)'),
        }"
        :disabled="disabled"
        @click="action.run"
      >
        {{ action.label }}
      </button>
    </div>
  </article>
</template>

<script setup>
import { t } from '@/i18n'

defineProps({
  title:     { type: String, required: true },
  subtitle:  { type: String, default: '' },
  status:    { type: String, required: true },
  highlight: { type: String, default: '' },
  rows:      { type: Array, required: true },    // [{ label, value, color? }]
  note:      { type: String, default: '' },
  actions:   { type: Array, required: true },    // [{ label, run, primary?, danger? }]
  disabled:  Boolean,
})

const OPEN = 'background: rgba(168,226,180,0.35); color: #2f6f43'
const CLOSED = 'background: rgba(148,163,184,0.2); color: var(--muted-foreground)'
const STATUS_STYLE = {
  HELD: OPEN, ACTIVE: OPEN, SOLD: CLOSED, WITHDRAWN: CLOSED,
  MATURED: 'background: rgba(249,199,132,0.35); color: #8a5a12',
}
</script>
