import { computed, ref, watch } from 'vue'
import { locale } from '@/i18n'
import { numberText, readNumber } from '@/utils/numberText'

// Text input for the savings amounts. The field keeps exactly what was typed or pasted
// and `set` gets the number it means, or NaN when that is not clear (see utils/numberText).
// After leaving the field a clear number is shown in the active language.
//   checked   ref: whether an unclear text may be pointed out; false while typing
export function useNumberInput({ kind, get, set, checked }) {
  const draft = ref(null) // text as typed; null shows the number

  const unclear = computed(() => Number.isNaN(get()))

  // An unclear text is only in the draft, so it stays.
  const redraw = () => { if (!unclear.value) draft.value = null }

  function onInput(e) {
    checked.value = false
    draft.value = e.target.value
    set(readNumber(kind, draft.value))
  }

  function onBlur() {
    redraw()
    const check = () => { checked.value = true }
    // Leaving by a click on a button: the error waits, or it would move the button away.
    if (document.querySelector('button:active')) addEventListener('mouseup', () => setTimeout(check), { once: true })
    else check()
  }

  watch(locale, redraw)

  return {
    display: computed(() => draft.value ?? numberText(kind, get())),
    unclear,
    onInput,
    onBlur,
  }
}
