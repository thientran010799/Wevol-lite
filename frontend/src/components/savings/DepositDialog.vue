<template>
  <SavingsDialog
    v-slot="{ error }"
    :title="t(deposit ? 'savings.deposit.editTitle' : 'savings.deposit.add')"
    :submit-label="t(deposit ? 'common.saveChanges' : 'savings.deposit.add')"
    :form="form"
    :rules="depositForm"
    :context="context"
    :submit="(body) => store.saveDeposit(body, deposit)"
  >
    <FormField v-slot="{ field }" :label="t('savings.deposit.bankName')" :error="error('bankName')">
      <input v-bind="field" v-model="form.bankName" type="text" :maxlength="LIMITS.name" />
    </FormField>
    <FormField
      v-slot="{ field }"
      :label="t('savings.deposit.accountLast4')"
      :hint="t('savings.deposit.accountHint')"
      :error="error('accountLast4')"
    >
      <input
        v-bind="field"
        v-model="form.accountLast4"
        type="text"
        autocomplete="off"
        :maxlength="LIMITS.accountLast4"
        :placeholder="t('common.optional')"
      />
    </FormField>
    <AmountField v-model="form.principal" :label="t('savings.deposit.principal')" :error="error('principal')" />
    <div class="grid grid-cols-2 gap-4">
      <AmountField
        v-model="form.annualRate"
        decimal
        unit="%"
        :label="t('savings.deposit.annualRate')"
        :error="error('annualRate')"
      />
      <AmountField
        v-model="form.termMonths"
        :unit="t('savings.deposit.monthUnit')"
        :label="t('savings.deposit.termMonths')"
        :error="error('termMonths')"
      />
    </div>
    <FormField v-slot="{ field }" :label="t('savings.deposit.startDate')" :error="error('startDate')">
      <input v-bind="field" v-model="form.startDate" type="date" :min="LIMITS.minDate" :max="deposit?.withdrawnDate || LIMITS.maxStartDate" />
    </FormField>
    <FormField v-slot="{ field }" :label="t('savings.deposit.payout') + ' *'" :error="error('interestPayout')">
      <select v-bind="field" v-model="form.interestPayout">
        <option v-for="payout in INTEREST_PAYOUTS" :key="payout" :value="payout">{{ t('savings.payout.' + payout) }}</option>
      </select>
    </FormField>
    <FormField v-slot="{ field }" :label="t('savings.note')" :error="error('note')">
      <textarea v-bind="field" v-model="form.note" rows="2" :maxlength="LIMITS.note" :placeholder="t('common.optional')" />
    </FormField>
  </SavingsDialog>
</template>

<script setup>
import { computed, reactive } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { INTEREST_PAYOUTS, LIMITS } from '@/constants/savings'
import { depositForm } from '@/utils/savingsForm'
import { t } from '@/i18n'
import SavingsDialog from './SavingsDialog.vue'
import FormField from './FormField.vue'
import AmountField from './AmountField.vue'

const props = defineProps({
  deposit: { type: Object, default: null }, // null adds a new one
})

const store = useSavingsStore()

const form = reactive({
  bankName:       props.deposit?.bankName || '',
  accountLast4:   props.deposit?.accountLast4 || '',
  principal:      props.deposit?.principal ?? null,
  annualRate:     props.deposit?.annualRate ?? null,
  termMonths:     props.deposit?.termMonths ?? null,
  startDate:      props.deposit?.startDate || store.overview.today,
  interestPayout: props.deposit?.interestPayout || INTEREST_PAYOUTS[0],
  note:           props.deposit?.note || '',
})

const context = computed(() => ({ withdrawnDate: props.deposit?.withdrawnDate }))
</script>
