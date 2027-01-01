<template>
  <SavingsDialog
    v-slot="{ error }"
    :title="t(holding ? 'savings.holding.editTitle' : 'savings.holding.add')"
    :submit-label="t(holding ? 'common.saveChanges' : 'savings.holding.add')"
    :form="form"
    :rules="goldForm"
    :context="context"
    :submit="(body) => store.saveGold(body, holding)"
  >
    <FormField v-slot="{ field }" :label="t('savings.holding.type')" :error="error('goldType')">
      <select v-bind="field" v-model="form.goldType">
        <option v-for="type in GOLD_TYPES" :key="type" :value="type">{{ t('savings.goldType.' + type) }}</option>
      </select>
    </FormField>
    <AmountField
      v-model="form.quantity"
      kind="quantity"
      :label="t('savings.holding.quantity')"
      :hint="t('savings.holding.equals', { count: toChi(form.quantity, form.unit) ?? 0 })"
      :error="error('quantityChi')"
    >
      <UnitSelect v-model="form.unit" />
    </AmountField>
    <AmountField v-model="form.buyPricePerChi" :label="t('savings.holding.buyPrice')" :error="error('buyPricePerChi')" />
    <FormField v-slot="{ field }" :label="t('savings.holding.buyDate')" :error="error('buyDate')">
      <input v-bind="field" v-model="form.buyDate" type="date" :min="LIMITS.minDate" :max="holding?.sellDate || store.overview.today" />
    </FormField>
    <FormField v-slot="{ field }" :label="t('savings.holding.shop')" :error="error('shop')">
      <input v-bind="field" v-model="form.shop" type="text" :maxlength="LIMITS.name" :placeholder="t('common.optional')" />
    </FormField>
    <FormField v-slot="{ field }" :label="t('savings.note')" :error="error('note')">
      <textarea v-bind="field" v-model="form.note" rows="2" :maxlength="LIMITS.note" :placeholder="t('common.optional')" />
    </FormField>
  </SavingsDialog>
</template>

<script setup>
import { computed, reactive } from 'vue'
import { useSavingsStore } from '@/stores/savings'
import { GOLD_TYPES, LIMITS } from '@/constants/savings'
import { goldForm, toChi } from '@/utils/savingsForm'
import { t } from '@/i18n'
import SavingsDialog from './SavingsDialog.vue'
import FormField from './FormField.vue'
import AmountField from './AmountField.vue'
import UnitSelect from './UnitSelect.vue'

const props = defineProps({
  holding: { type: Object, default: null }, // null adds a new one
})

const store = useSavingsStore()

const form = reactive({
  goldType:       props.holding?.goldType || GOLD_TYPES[0],
  quantity:       props.holding?.quantityChi ?? null,
  unit:           'CHI',
  buyPricePerChi: props.holding?.buyPricePerChi ?? null,
  buyDate:        props.holding?.buyDate || store.overview.today,
  shop:           props.holding?.shop || '',
  note:           props.holding?.note || '',
})

const context = computed(() => ({ today: store.overview.today, sellDate: props.holding?.sellDate }))
</script>
