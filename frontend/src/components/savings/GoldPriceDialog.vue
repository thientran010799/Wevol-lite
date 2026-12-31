<template>
  <SavingsDialog
    v-slot="{ error }"
    :title="t('savings.goldType.' + price.goldType)"
    :submit-label="t('savings.price.save')"
    :form="form"
    :rules="priceForm"
    :submit="(body) => store.saveGoldPrice(price.goldType, body)"
  >
    <AmountField v-model="form.pricePerChi" :label="t('savings.price.label')" :error="error('pricePerChi')" />
  </SavingsDialog>
</template>

<script setup>
import { reactive } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { priceForm } from '@/utils/savingsForm'
import { t } from '@/i18n'
import SavingsDialog from './SavingsDialog.vue'
import AmountField from './AmountField.vue'

const props = defineProps({
  price: { type: Object, required: true }, // an entry of overview.goldPrices
})

const store = useSavingsStore()

const form = reactive({ pricePerChi: props.price.pricePerChi })
</script>
