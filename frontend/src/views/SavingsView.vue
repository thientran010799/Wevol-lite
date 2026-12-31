<template>
  <div>
    <header class="mb-8">
      <h1 class="text-3xl font-bold" style="color: var(--foreground)">{{ t('savings.title') }}</h1>
      <p class="text-sm" style="color: var(--muted-foreground)">{{ t('savings.subtitle') }}</p>
    </header>

    <!-- A failed first load is never shown as "nothing saved" -->
    <div v-if="store.loadError" role="alert"
         class="mb-6 px-4 py-3 rounded-lg text-sm text-red-700 bg-red-50 border border-red-200 flex flex-wrap items-center justify-between gap-3">
      <span>{{ t(data ? 'savings.errors.refresh' : 'savings.errors.load') }}</span>
      <button class="font-semibold underline cursor-pointer" @click="store.fetchOverview()">{{ t('savings.retry') }}</button>
    </div>

    <div v-if="!data && store.loading" class="space-y-6">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div class="skeleton h-64" />
        <div class="skeleton h-64" />
      </div>
      <div class="skeleton h-40" />
      <div class="skeleton h-40" />
    </div>

    <div v-else-if="data" class="space-y-8">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <!-- Summary -->
        <section class="rounded-2xl p-5 min-w-0" style="background: var(--gradient-soft)" data-summary>
          <h2 class="text-sm font-medium" style="color: var(--muted-foreground)">{{ t('savings.total') }}</h2>
          <p class="text-3xl font-bold [overflow-wrap:anywhere]" style="color: var(--foreground)">{{ formatVnd(summary.totalSavings) }}</p>

          <div class="mt-4 h-2 rounded-full overflow-hidden flex" style="background: rgba(255,255,255,0.7)" aria-hidden="true">
            <div :style="{ width: summary.goldPercent + '%', background: '#e3b341' }" />
            <div :style="{ width: summary.bankPercent + '%', background: 'var(--pastel-blue-dark)' }" />
          </div>

          <dl class="mt-4 grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-3 text-sm">
            <div v-for="row in summaryRows" :key="row.label" class="min-w-0">
              <dt class="flex items-center gap-1.5" style="color: var(--muted-foreground)">
                <span v-if="row.dot" class="w-2 h-2 rounded-full shrink-0" :style="{ background: row.dot }" />{{ row.label }}
              </dt>
              <dd class="font-semibold [overflow-wrap:anywhere]" :style="{ color: row.color || 'var(--foreground)' }">{{ row.value }}</dd>
            </div>
          </dl>
          <p v-if="hasUnpricedGold" class="mt-3 text-xs" style="color: var(--muted-foreground)">{{ t('savings.atCost') }}</p>
        </section>

        <!-- Prices -->
        <section class="rounded-2xl p-5 min-w-0" style="background: var(--card); border: 1px solid var(--border)">
          <h2 class="text-sm font-medium mb-2" style="color: var(--muted-foreground)">{{ t('savings.price.title') }}</h2>
          <ul>
            <li v-for="price in data.goldPrices" :key="price.goldType" class="py-1.5 flex items-center gap-3" :data-price="price.goldType">
              <div class="flex-1 min-w-0">
                <p class="text-sm font-medium" style="color: var(--foreground)">{{ t('savings.goldType.' + price.goldType) }}</p>
                <p v-if="price.updatedAt" class="text-xs" style="color: var(--muted-foreground)">
                  {{ t('savings.price.updated', { time: formatDateTime(price.updatedAt) }) }}
                </p>
              </div>
              <p class="text-sm text-right" :style="{ color: price.pricePerChi == null ? 'var(--muted-foreground)' : 'var(--foreground)' }">
                {{ price.pricePerChi == null ? t('savings.price.none') : formatVnd(price.pricePerChi) }}
              </p>
              <button
                class="shrink-0 w-9 h-9 rounded-lg flex items-center justify-center cursor-pointer disabled:opacity-50"
                style="border: 1px solid var(--border); color: var(--muted-foreground)"
                :aria-label="t('savings.price.edit', { type: t('savings.goldType.' + price.goldType) })"
                :title="t('savings.price.edit', { type: t('savings.goldType.' + price.goldType) })"
                :disabled="store.pending"
                @click="open(GoldPriceDialog, { price })"
              >
                <Pencil class="w-4 h-4" />
              </button>
            </li>
          </ul>
        </section>
      </div>

      <SavingsSection
        :title="t('savings.gold')"
        :items="data.goldHoldings"
        closed="SOLD"
        emoji="🪙"
        :empty="t('savings.holding.empty')"
        :empty-all="t('savings.holding.emptyAll')"
        :add-label="t('savings.holding.add')"
        :disabled="store.pending"
        data-section="gold"
        @add="open(GoldHoldingDialog)"
      >
        <template #default="{ item }">
          <SavingsCard
            :title="t('savings.goldType.' + item.goldType)"
            :subtitle="t('savings.chi', { count: item.quantityChi })"
            :status="item.status"
            :rows="goldRows(item)"
            :note="item.note || ''"
            :actions="goldActions(item)"
            :disabled="store.pending"
          />
        </template>
      </SavingsSection>

      <SavingsSection
        :title="t('savings.bank')"
        :items="data.deposits"
        closed="WITHDRAWN"
        emoji="🏦"
        :empty="t('savings.deposit.empty')"
        :empty-all="t('savings.deposit.emptyAll')"
        :add-label="t('savings.deposit.add')"
        :disabled="store.pending"
        data-section="deposits"
        @add="open(DepositDialog)"
      >
        <template #default="{ item }">
          <SavingsCard
            :title="item.bankName"
            :subtitle="item.accountLast4 ? '•••• ' + item.accountLast4 : ''"
            :status="item.status"
            :highlight="item.maturingSoon ? t('savings.deposit.maturesIn', { count: item.daysUntilMaturity }) : ''"
            :rows="depositRows(item)"
            :note="item.note || ''"
            :actions="depositActions(item)"
            :disabled="store.pending"
          />
        </template>
      </SavingsSection>
    </div>

    <component
      :is="dialog.component"
      v-if="dialog"
      :key="dialog.key"
      v-bind="dialog.props"
      :conflict="conflict"
      @close="dialog = null"
      @reload="reopen"
    />

    <DeleteConfirmDialog
      :model-value="!!deleting"
      :title="deleting?.title()"
      @update:model-value="deleting = null"
      @confirm="run(deleting.remove)"
    />

    <!-- Fixed, so it is seen wherever the page is scrolled to -->
    <div v-if="failure" role="alert"
         class="fixed left-4 right-4 bottom-28 md:left-auto md:right-6 md:bottom-6 md:max-w-md px-4 py-3 rounded-lg text-sm text-red-700 bg-red-50 border border-red-200 shadow-lg flex items-start gap-3"
         style="z-index: 45">
      <span class="flex-1">{{ t(failure.key, failure.params) }}</span>
      <button class="shrink-0 cursor-pointer" :aria-label="t('savings.close')" @click="failure = null"><X class="w-5 h-5" /></button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, shallowRef } from 'vue'
import { useEventListener } from '@vueuse/core'
import { Pencil, X } from '@lucide/vue'
import { useSavingsStore } from '@/stores/savings'
import { recordConflict } from '@/utils/savingsForm'
import { t, formatDate, formatDateTime, formatPercent, formatVnd, toMessage } from '@/i18n'
import DeleteConfirmDialog from '@/components/DeleteConfirmDialog.vue'
import SavingsCard from '@/components/savings/SavingsCard.vue'
import SavingsSection from '@/components/savings/SavingsSection.vue'
import GoldHoldingDialog from '@/components/savings/GoldHoldingDialog.vue'
import SellGoldDialog from '@/components/savings/SellGoldDialog.vue'
import GoldPriceDialog from '@/components/savings/GoldPriceDialog.vue'
import DepositDialog from '@/components/savings/DepositDialog.vue'
import WithdrawDepositDialog from '@/components/savings/WithdrawDepositDialog.vue'

const store = useSavingsStore()
const data = computed(() => store.overview)
const summary = computed(() => store.overview.summary)

onMounted(() => store.fetchOverview())

// A page left open overnight would keep yesterday's statuses and refuse today's date.
useEventListener(document, 'visibilitychange', () => {
  if (document.hidden || !data.value || store.pending) return
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date())
  if (today !== data.value.today) store.fetchOverview()
})

// ── Texts ────────────────────────────────────────────────────────────────────

const gainColor = (amount) => (amount > 0 ? '#2f7a4b' : amount < 0 ? 'var(--destructive)' : undefined)
const gain = (label, amount, percent) => ({
  label,
  value: formatVnd(amount, { signed: true }) + (percent == null ? '' : ` (${formatPercent(percent, { signed: true })})`),
  color: gainColor(amount),
})

const summaryRows = computed(() => [
  { label: t('savings.gold'), value: `${formatVnd(summary.value.goldValue)} (${formatPercent(summary.value.goldPercent)})`, dot: '#e3b341' },
  { label: t('savings.bank'), value: `${formatVnd(summary.value.bankPrincipal)} (${formatPercent(summary.value.bankPercent)})`, dot: 'var(--pastel-blue-dark)' },
  gain(t('savings.goldProfit'), summary.value.goldUnrealizedProfit),
  { label: t('savings.bankInterest'), value: formatVnd(summary.value.expectedBankInterest) },
])

const hasUnpricedGold = computed(() =>
  data.value.goldHoldings.some(h => h.status === 'HELD' && h.currentPricePerChi == null))

const onDate = (date, price) => `${formatDate(date)}, ${t('savings.perChi', { amount: formatVnd(price) })}`

function goldRows(h) {
  const rows = [
    { label: t('savings.holding.bought'), value: onDate(h.buyDate, h.buyPricePerChi) },
    { label: t('savings.holding.cost'), value: formatVnd(h.totalCost) },
  ]
  if (h.status === 'SOLD') {
    rows.push(
      { label: t('savings.holding.sold'), value: onDate(h.sellDate, h.sellPricePerChi) },
      gain(t('savings.holding.realized'), h.realizedProfit),
    )
  } else if (h.currentPricePerChi == null) {
    rows.push({ label: t('savings.holding.value'), value: t('savings.price.none'), color: 'var(--muted-foreground)' })
  } else {
    rows.push(
      { label: t('savings.holding.value'), value: formatVnd(h.currentValue) },
      gain(t('savings.holding.profit'), h.unrealizedProfit, h.unrealizedProfitPercent),
    )
  }
  if (h.shop) rows.push({ label: t('savings.holding.shop'), value: h.shop })
  return rows
}

function depositRows(d) {
  const rows = [
    { label: t('savings.deposit.principalShort'), value: formatVnd(d.principal) },
    { label: t('savings.deposit.rateAndTerm'), value: t('savings.deposit.rateTerm', { rate: formatPercent(d.annualRate), count: d.termMonths }) },
    { label: t('savings.deposit.payout'), value: t('savings.payout.' + d.interestPayout) },
    { label: t('savings.deposit.started'), value: formatDate(d.startDate) },
    { label: t('savings.deposit.maturity'), value: formatDate(d.maturityDate) },
    { label: t('savings.deposit.interest'), value: formatVnd(d.expectedInterest) },
    { label: t('savings.deposit.expectedTotal'), value: formatVnd(d.expectedTotal) },
  ]
  if (d.status === 'WITHDRAWN') {
    rows.push(
      { label: t('savings.deposit.withdrawn'), value: formatDate(d.withdrawnDate) },
      { label: t('savings.deposit.received'), value: formatVnd(d.withdrawnAmount) },
    )
  }
  return rows
}

// ── Actions ──────────────────────────────────────────────────────────────────

const failure = ref(null) // { key, params } of the last action outside a dialog
async function run(action) {
  if (store.pending) return
  failure.value = null
  try {
    await action()
  } catch (e) {
    failure.value = toMessage(e)
  }
}

const deleting = shallowRef(null) // { title(), remove() } while asking

function goldActions(h) {
  return [
    h.status === 'HELD'
      ? { label: t('savings.holding.sell'), primary: true, run: () => open(SellGoldDialog, { holding: h }, ['HELD']) }
      : { label: t('savings.holding.revert'), run: () => run(() => store.revertGold(h.id)) },
    { label: t('savings.edit'), run: () => open(GoldHoldingDialog, { holding: h }) },
    {
      label: t('common.delete'),
      danger: true,
      run: () => {
        deleting.value = {
          title: () => t('savings.holding.deleteTitle', { count: h.quantityChi, type: t('savings.goldType.' + h.goldType) }),
          remove: () => store.removeGold(h.id),
        }
      },
    },
  ]
}

function depositActions(d) {
  const actions = [
    { label: t('savings.edit'), run: () => open(DepositDialog, { deposit: d }) },
    {
      label: t('common.delete'),
      danger: true,
      run: () => {
        deleting.value = {
          title: () => t('savings.deposit.deleteTitle', { amount: formatVnd(d.principal) }),
          remove: () => store.removeDeposit(d.id),
        }
      },
    },
  ]
  if (d.status === 'WITHDRAWN') {
    actions.unshift({ label: t('savings.deposit.undo'), run: () => run(() => store.undoWithdrawDeposit(d.id)) })
  } else if (d.startDate <= data.value.today) {
    actions.unshift({
      label: t('savings.deposit.withdraw'),
      primary: true,
      run: () => open(WithdrawDepositDialog, { deposit: d }, ['ACTIVE', 'MATURED']),
    })
  }
  return actions
}

// ── Dialogs ──────────────────────────────────────────────────────────────────

// A dialog keeps the copy of the record it was opened with. When a reload shows that the
// record changed since, saving is blocked until the form is filled again from the latest
// data, so an old form can never be applied to a record its user has not seen.
const dialog = shallowRef(null) // { component, props, needs, key }
let opened = 0

function open(component, props = {}, needs = null) {
  failure.value = null
  dialog.value = { component, props, needs, key: ++opened }
}

const latestOf = ({ holding, deposit }) => (holding
  ? data.value.goldHoldings.find(h => h.id === holding.id)
  : data.value.deposits.find(d => d.id === deposit?.id))

const conflict = computed(() => {
  if (!dialog.value) return ''
  const { props, needs } = dialog.value
  return recordConflict(props.holding || props.deposit, latestOf(props), needs)
})

function reopen() {
  const { component, props, needs } = dialog.value
  open(component, { [props.holding ? 'holding' : 'deposit']: latestOf(props) }, needs)
}
</script>
