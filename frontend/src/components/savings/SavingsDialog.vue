<template>
  <Teleport to="body">
    <div
      class="fixed inset-0 z-50 flex items-center justify-center p-4"
      style="background: rgba(0,0,0,0.4)"
      @click.self="close"
    >
      <form
        ref="panel"
        novalidate
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="w-full max-w-md max-h-full overflow-y-auto rounded-2xl p-6 sm:p-8 shadow-xl"
        style="background: var(--color-surface); border: 1px solid var(--color-border)"
        @submit.prevent="save"
      >
        <h2 class="text-lg font-bold mb-6" style="color: var(--color-text)">{{ title }}</h2>

        <div class="space-y-4">
          <slot :error="errorOf" />
        </div>

        <div class="mt-6 space-y-3" aria-live="polite">
          <p v-if="failure" data-form-error class="px-4 py-3 rounded-lg text-sm text-red-700 bg-red-50 border border-red-200">
            {{ t(failure.key, failure.params) }}
          </p>
          <div v-if="conflict" data-conflict class="px-4 py-3 rounded-lg text-sm text-amber-800 bg-amber-50 border border-amber-200">
            <p>{{ t('savings.conflict.' + conflict) }}</p>
            <button v-if="conflict === 'changed'" type="button" class="mt-2 font-semibold underline cursor-pointer" @click="emit('reload')">
              {{ t('savings.conflict.loadLatest') }}
            </button>
          </div>
        </div>

        <div class="mt-6 flex justify-end gap-3">
          <button
            type="button"
            class="px-5 py-2 rounded-lg text-sm font-medium transition cursor-pointer disabled:opacity-50"
            style="color: var(--color-text-muted); background: var(--color-bg); border: 1px solid var(--color-border)"
            :disabled="store.pending"
            @click="close"
          >
            {{ t(conflict ? 'savings.close' : 'common.cancel') }}
          </button>
          <button
            type="submit"
            class="px-5 py-2 rounded-lg text-sm font-medium text-white transition cursor-pointer disabled:opacity-50"
            style="background: var(--color-primary-dark)"
            :disabled="store.pending || !!conflict"
          >
            {{ store.pending ? t('common.saving') : submitLabel }}
          </button>
        </div>
      </form>
    </div>
  </Teleport>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { t, toMessage } from '@/i18n'

// Shared frame of the savings dialogs: checks the form, sends it, and shows the errors
// while keeping the input. The parent mounts a dialog to open it.
const props = defineProps({
  title:       { type: String, required: true },
  submitLabel: { type: String, required: true },
  form:        { type: Object, required: true },   // values typed so far
  rules:       { type: Object, required: true },   // one of the forms in utils/savingsForm
  context:     { type: Object, default: () => ({}) },
  submit:      { type: Function, required: true }, // (body) => Promise
  conflict:    { type: String, default: '' },      // see recordConflict(): blocks saving
})
const emit = defineEmits(['close', 'reload'])

const store = useSavingsStore()
const panel = ref(null)
const invalid = ref([])   // field names
const failure = ref(null) // { key, params }

const errorOf = (field) =>
  (invalid.value.includes(field) ? props.rules.messages(props.context)[field] : null)

// An error goes away as soon as its field is corrected.
watch(() => props.form, (form) => {
  if (!invalid.value.length) return
  const failing = props.rules.check(form, props.context)
  invalid.value = invalid.value.filter(field => failing.includes(field))
}, { deep: true })

function close() {
  if (!store.pending) emit('close')
}

async function save() {
  // Also stops a second click that arrives before the button is disabled.
  if (store.pending || props.conflict) return
  failure.value = null
  invalid.value = props.rules.check(props.form, props.context)
  if (!invalid.value.length) {
    try {
      await props.submit(props.rules.body(props.form))
      emit('close')
      return
    } catch (e) {
      const texts = props.rules.messages(props.context)
      invalid.value = (e.fields || []).filter(field => texts[field])
      if (!invalid.value.length) failure.value = toMessage(e)
    }
  }
  await nextTick()
  panel.value?.querySelector('[data-field-error], [data-form-error]')?.scrollIntoView({ block: 'center' })
}
</script>
