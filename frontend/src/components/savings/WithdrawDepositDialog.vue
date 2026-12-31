<template>
  <SavingsDialog
    v-slot="{ error }"
    :title="t('savings.deposit.withdrawTitle')"
    :submit-label="t('common.save')"
    :form="form"
    :rules="withdrawalForm"
    :context="context"
    :submit="(body) => store.withdrawDeposit(body, deposit)"
  >
    <p class="text-sm font-semibold [overflow-wrap:anywhere]" style="color: var(--color-text)">{{ deposit.bankName }}</p>
    <AmountField
      v-model="form.withdrawnAmount"
      :label="t('savings.deposit.withdrawnAmount')"
      :hint="t('savings.deposit.expected', { amount: formatVnd(deposit.expectedTotal) })"
      :error="error('withdrawnAmount')"
    />
    <FormField v-slot="{ field }" :label="t('savings.deposit.withdrawnDate')" :error="error('withdrawnDate')">
      <input v-bind="field" v-model="form.withdrawnDate" type="date" :min="deposit.startDate" :max="store.overview.today" />
    </FormField>
  </SavingsDialog>
</template>

<script setup>
import { computed, reactive } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { withdrawalForm } from '@/utils/savingsForm'
import { t, formatVnd } from '@/i18n'
import SavingsDialog from './SavingsDialog.vue'
import FormField from './FormField.vue'
import AmountField from './AmountField.vue'

const props = defineProps({
  deposit: { type: Object, required: true },
})

const store = useSavingsStore()

const form = reactive({
  withdrawnDate:   store.overview.today,
  withdrawnAmount: null,
})

const context = computed(() => ({ today: store.overview.today, deposit: props.deposit }))
</script>
