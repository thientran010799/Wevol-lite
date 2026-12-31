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
        tabindex="-1"
        :aria-label="title"
        class="w-full max-w-md max-h-full overflow-y-auto outline-none rounded-2xl p-6 sm:p-8 shadow-xl"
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
import { nextTick, onMounted, onUnmounted, provide, ref, watch } from 'vue'
import { useEventListener } from '@vueuse/core'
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

const saveAttempts = ref(0) // amount fields point out an unclear text on each one
provide('saveAttempts', saveAttempts)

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

// ── Keyboard ─────────────────────────────────────────────────────────────────

// The dialog is teleported out of the app, so the whole app can be made inert: nothing
// behind the dialog can be focused or activated.
const app = document.getElementById('app')
let opener = null
let origin = null

onMounted(() => {
  opener = document.activeElement
  origin = opener?.closest('[data-dialog-origin]')
  app.inert = true
  panel.value.focus()
})

onUnmounted(() => {
  app.inert = false
  const target = opener?.isConnected ? opener : origin // the change may have removed the opener
  target?.focus({ preventScroll: true })
})

// On the document: a button that becomes disabled while saving loses the focus.
useEventListener(document, 'keydown', (e) => {
  if (e.key === 'Escape' && !e.isComposing) close()
  if (e.key === 'Tab') keepInside(e)
})

function keepInside(e) {
  const controls = panel.value.querySelectorAll('input, select, textarea, button:not(:disabled)')
  const first = controls[0]
  const last = controls[controls.length - 1]
  const active = document.activeElement
  const inside = panel.value.contains(active) && active !== panel.value
  const target = e.shiftKey
    ? (!inside || active === first) && last
    : (!inside || active === last) && first
  if (!target) return
  e.preventDefault()
  target.focus()
}

async function save() {
  // Also stops a second click that arrives before the button is disabled.
  if (store.pending || props.conflict) return
  failure.value = null
  saveAttempts.value++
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
  if (!panel.value?.contains(document.activeElement)) panel.value?.focus()
  panel.value?.querySelector('[data-field-error], [data-form-error]')?.scrollIntoView({ block: 'center' })
}
</script>
