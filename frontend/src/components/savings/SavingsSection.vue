<template>
  <!-- Focusable, so a closed dialog can return here when its button is gone -->
  <section tabindex="-1" class="outline-none" data-dialog-origin>
    <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
      <h2 class="text-lg font-bold" style="color: var(--foreground)">{{ title }}</h2>
      <div class="flex flex-wrap items-center gap-2">
        <div
          role="group"
          :aria-label="t('savings.showing', { section: title })"
          class="flex rounded-lg p-0.5"
          style="background: var(--card); border: 1px solid var(--border)"
        >
          <button
            v-for="option in FILTERS"
            :key="option"
            class="px-3 py-1.5 rounded-md text-xs font-medium whitespace-nowrap cursor-pointer"
            :style="filter === option
              ? 'background: var(--pastel-blue-light); color: var(--foreground)'
              : 'color: var(--muted-foreground)'"
            :aria-pressed="filter === option"
            @click="filter = option"
          >
            {{ t('savings.' + option) }}
          </button>
        </div>
        <button v-if="shown.length" class="add" :disabled="disabled" @click="emit('add')">
          <Plus class="w-4 h-4" />{{ addLabel }}
        </button>
      </div>
    </div>

    <div v-if="shown.length" class="grid grid-cols-1 lg:grid-cols-2 gap-4">
      <slot v-for="item in shown" :key="item.id" :item="item" />
    </div>
    <template v-else>
      <EmptyState :emoji="emoji" :message="emptyMessage" />
      <div class="mt-4 flex justify-center">
        <button class="add" :disabled="disabled" @click="emit('add')">
          <Plus class="w-4 h-4" />{{ addLabel }}
        </button>
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import { Plus } from '@lucide/vue'
import { t } from '@/i18n'
import EmptyState from '@/components/EmptyState.vue'

const FILTERS = ['active', 'all']

const props = defineProps({
  title:    { type: String, required: true },
  items:    { type: Array, required: true },
  closed:   { type: String, required: true }, // status hidden by the "active" filter
  emoji:    { type: String, required: true },
  empty:    { type: String, required: true }, // message with the "active" filter
  emptyAll: { type: String, required: true },
  addLabel: { type: String, required: true },
  disabled: Boolean,
})
const emit = defineEmits(['add'])

const filter = ref('active')

const shown = computed(() => (filter.value === 'all'
  ? props.items
  : props.items.filter(item => item.status !== props.closed)))
const emptyMessage = computed(() => (props.items.length ? props.empty : props.emptyAll))
</script>

<style scoped>
.add {
  display: flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.5rem 0.875rem;
  border-radius: 0.5rem;
  background: var(--pastel-blue-dark);
  color: white;
  font-size: 0.875rem;
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
}
.add:disabled {
  opacity: 0.5;
}
</style>
