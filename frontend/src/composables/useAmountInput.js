import { computed, ref, watch } from 'vue'
import { locale } from '@/i18n'
import { amountToText, formatAmountInput, groupAmount, parseAmount, sanitizeAmount } from '@/i18n/amount'

// Text input for an amount whose form field holds a number (or null). The text exists
// only while the field is focused, and `set` runs only when the user types: focusing,
// blurring or switching language can never change an unedited amount.
//   get / set   read and write the number
//   currency    () => currency code, sets the decimals shown while not focused
//   live        group thousands while typing, instead of only after leaving the field
export function useAmountInput({ get, set, currency = () => null, live = false }) {
  const draft = ref(null) // string while focused, otherwise null

  const render = (text) => (live ? groupAmount(text) : sanitizeAmount(text))
  const draftFromValue = () => render(amountToText(get()))

  const display = computed(() => draft.value ?? formatAmountInput(get(), currency()))

  function onFocus() {
    draft.value = draftFromValue()
  }

  function onInput(e) {
    const text = render(e.target.value)
    // Written directly too: when the draft does not change, Vue leaves the typed text in place.
    e.target.value = text
    draft.value = text
    set(parseAmount(text))
  }

  function reset() {
    draft.value = null
  }

  watch(locale, () => {
    if (draft.value !== null) draft.value = draftFromValue()
  })

  return { display, onFocus, onInput, onBlur: reset, reset }
}
