<template>
  <div class="max-w-xl space-y-6">

    <div>
      <h2 class="text-lg font-semibold" style="color: var(--color-text)">{{ t('profile.title') }}</h2>
      <p class="text-sm mt-1" style="color: var(--color-text-muted)">{{ t('profile.subtitle') }}</p>
    </div>

    <!-- Couple card -->
    <div class="rounded-2xl p-6 space-y-4" style="background: var(--color-surface); border: 1px solid var(--color-border)">
      <h3 class="text-sm font-semibold" style="color: var(--color-text)">{{ t('profile.details') }}</h3>

      <div>
        <label class="block text-sm font-medium mb-1" style="color: var(--color-text)">{{ t('profile.name') }}</label>
        <input
          v-model="form.coupleName"
          type="text"
          :placeholder="t('profile.namePlaceholder')"
          class="w-full rounded-lg px-4 py-2.5 text-sm outline-none transition focus:ring-2"
          style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text); --tw-ring-color: var(--color-primary)"
        />
      </div>

      <div>
        <label class="block text-sm font-medium mb-1" style="color: var(--color-text)">
          {{ t('profile.startDate') }}
          <span class="font-normal" style="color: var(--color-text-muted)">{{ t('profile.startDateHint') }}</span>
        </label>
        <input
          v-model="form.startDate"
          type="date"
          class="w-full rounded-lg px-4 py-2.5 text-sm outline-none transition focus:ring-2"
          style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text); --tw-ring-color: var(--color-primary)"
        />
      </div>

      <div>
        <label class="block text-sm font-medium mb-1" style="color: var(--color-text)">
          {{ t('profile.anniversary') }}
          <span class="font-normal" style="color: var(--color-text-muted)">{{ t('profile.anniversaryHint') }}</span>
        </label>
        <input
          v-model="form.anniversary"
          type="date"
          class="w-full rounded-lg px-4 py-2.5 text-sm outline-none transition focus:ring-2"
          style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text); --tw-ring-color: var(--color-primary)"
        />
      </div>
    </div>

    <div v-if="saved" class="px-4 py-3 rounded-lg text-sm text-green-700 bg-green-50 border border-green-200">
      {{ t('profile.saved') }}
    </div>
    <div v-if="saveError" class="px-4 py-3 rounded-lg text-sm text-red-700 bg-red-50 border border-red-200">
      {{ t('profile.saveFailed', saveError) }}
    </div>

    <button
      class="w-full py-3 rounded-lg font-semibold text-sm text-white transition disabled:opacity-50"
      style="background: var(--color-primary)"
      :disabled="saving"
      @click="save"
      @mouseover="e => !saving && (e.currentTarget.style.background = 'var(--color-primary-dark)')"
      @mouseleave="e => e.currentTarget.style.background = 'var(--color-primary)'"
    >
      {{ t(saving ? 'common.saving' : 'common.saveChanges') }}
    </button>

    <!-- Language: applies at once and is not part of the form above -->
    <div class="rounded-2xl p-6 space-y-4" style="background: var(--color-surface); border: 1px solid var(--color-border)">
      <div>
        <h3 id="language-heading" class="text-sm font-semibold" style="color: var(--color-text)">{{ t('profile.language') }}</h3>
        <p class="text-sm mt-1" style="color: var(--color-text-muted)">{{ t('profile.languageHint') }}</p>
      </div>
      <div class="grid grid-cols-2 gap-3" role="group" aria-labelledby="language-heading">
        <button
          v-for="option in LOCALES"
          :key="option.value"
          type="button"
          class="py-2.5 rounded-lg text-sm font-medium transition cursor-pointer"
          :style="locale === option.value ? languageActiveStyle : languageDefaultStyle"
          :lang="option.value"
          :aria-pressed="locale === option.value"
          @click="setLocale(option.value)"
        >
          {{ option.label }}
        </button>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { t, locale, setLocale, LOCALES } from '@/i18n'

const auth = useAuthStore()

const languageActiveStyle  = 'background: rgba(201,169,110,0.2); border: 1.5px solid var(--color-primary); color: var(--color-primary)'
const languageDefaultStyle = 'background: var(--color-bg); border: 1.5px solid var(--color-border); color: var(--color-text-muted)'

const form = ref({
  coupleName:  auth.couple?.name || '',
  startDate:   auth.couple?.start_date || '',
  anniversary: auth.couple?.anniversary || '',
})

const saved = ref(false)
const saveError = ref(null) // { detail }; only the English text shows the detail
const saving = ref(false)

async function save() {
  saving.value = true
  saveError.value = null
  try {
    await auth.updateCouple({
      name:        form.value.coupleName.trim() || 'Us',
      start_date:  form.value.startDate || null,
      anniversary: form.value.anniversary || null,
    })
    saved.value = true
    setTimeout(() => { saved.value = false }, 3000)
  } catch (e) {
    saveError.value = { detail: e?.response?.data?.message || e?.message || 'unknown error' }
  } finally {
    saving.value = false
  }
}
</script>
