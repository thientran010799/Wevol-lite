<template>
  <SavingsDialog
    v-slot="{ error }"
    :title="t('savings.holding.sellTitle')"
    :submit-label="t('savings.holding.sell')"
    :form="form"
    :rules="saleForm"
    :context="context"
    :submit="(body) => store.sellGold(body, holding)"
  >
    <p class="text-sm" style="color: var(--color-text)">
      <span class="font-semibold">{{ t('savings.goldType.' + holding.goldType) }}</span><br>
      {{ t('savings.holding.held', { count: holding.quantityChi }) }}
    </p>
    <AmountField
      v-model="form.quantity"
      kind="quantity"
      :label="t('savings.holding.sellQuantity')"
      :hint="t('savings.holding.equals', { count: toChi(form.quantity, form.unit) ?? 0 })"
      :error="error('quantityChi')"
    >
      <UnitSelect v-model="form.unit" />
    </AmountField>
    <AmountField v-model="form.sellPricePerChi" :label="t('savings.holding.sellPrice')" :error="error('sellPricePerChi')" />
    <FormField v-slot="{ field }" :label="t('savings.holding.sellDate')" :error="error('sellDate')">
      <input v-bind="field" v-model="form.sellDate" type="date" :min="holding.buyDate" :max="store.overview.today" />
    </FormField>
  </SavingsDialog>
</template>

<script setup>
import { computed, reactive } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { saleForm, toChi } from '@/utils/savingsForm'
import { t } from '@/i18n'
import SavingsDialog from './SavingsDialog.vue'
import FormField from './FormField.vue'
import AmountField from './AmountField.vue'
import UnitSelect from './UnitSelect.vue'

const props = defineProps({
  holding: { type: Object, required: true },
})

const store = useSavingsStore()

const form = reactive({
  quantity:        null,
  unit:            'CHI',
  sellPricePerChi: null,
  sellDate:        store.overview.today,
})

const context = computed(() => ({ today: store.overview.today, holding: props.holding }))
</script>
