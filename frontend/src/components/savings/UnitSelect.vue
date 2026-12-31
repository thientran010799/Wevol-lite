<template>
  <select v-model="unit" :aria-label="t('savings.unit.label')" style="width: 6.5rem; flex-shrink: 0">
    <option v-for="value in GOLD_UNITS" :key="value" :value="value">{{ t('savings.unit.' + value) }}</option>
  </select>
</template>

<script setup>
import { GOLD_UNITS } from '@/constants/savings'
import { t } from '@/i18n'

const unit = defineModel({ type: String, required: true })
</script>
