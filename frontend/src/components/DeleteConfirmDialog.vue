<template>
  <Teleport to="body">
    <div v-if="modelValue" class="fixed inset-0 z-50 flex items-center justify-center p-4"
         style="background: rgba(0,0,0,0.4)">
      <div class="w-full max-w-sm rounded-2xl p-7 shadow-xl"
           style="background: var(--color-surface); border: 1px solid var(--color-border)">
        <h3 class="text-base font-bold mb-2" style="color: var(--color-text)">{{ title || t('dialog.deleteTitle') }}</h3>
        <p class="text-sm mb-6" style="color: var(--color-text-muted)">{{ t('dialog.deleteText') }}</p>
        <div class="flex justify-end gap-3">
          <button class="px-4 py-2 rounded-lg text-sm font-medium"
                  style="color: var(--color-text-muted); background: var(--color-bg); border: 1px solid var(--color-border)"
                  @click="emit('update:modelValue', false)">
            {{ t('common.cancel') }}
          </button>
          <button class="px-4 py-2 rounded-lg text-sm font-medium text-white"
                  style="background: #e07070"
                  @click="confirm">
            {{ t('common.delete') }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { t } from '@/i18n'

defineProps({
  modelValue: Boolean,
  title: { type: String, default: '' }, // empty → translated default,
})
const emit = defineEmits(['update:modelValue', 'confirm'])

function confirm() {
  emit('confirm')
  emit('update:modelValue', false)
}
</script>
