import { computed, ref, watch } from 'vue'
import { locale } from '@/i18n'
import { numberText, readNumber } from '@/utils/numberText'

// Text input for the savings amounts. The field keeps exactly what was typed or pasted
// and `set` gets the number it means, or NaN when that is not clear (see utils/numberText).
// After leaving the field a clear number is shown in the active language.
//   checked   ref: whether an unclear text may be pointed out; false while typing
export function useNumberInput({ kind, get, set, checked }) {
  const draft = ref(null) // text as typed; null shows the number
  const plain = ref(false) // whole đồng being edited: digits only, see startEditing

  const unclear = computed(() => Number.isNaN(get()))
  const display = computed(() => draft.value ?? (plain.value ? String(get() ?? '') : numberText(kind, get())))

  // An unclear text is only in the draft, so it stays.
  const redraw = () => { if (!unclear.value) draft.value = null }

  // An amount is edited without its thousands separators: removing one digit of 500.000
  // would leave 500.00, which is not what the user means. Same place among the digits.
  function startEditing(el) {
    if (kind !== 'whole' || plain.value || document.activeElement !== el) return
    plain.value = true
    redraw()
    if (el.value === display.value) return
    const [start, end] = [el.selectionStart, el.selectionEnd]
      .map(position => el.value.slice(0, position).replace(/\D/g, '').length)
    el.value = display.value
    el.setSelectionRange(start, end)
  }

  // Later, because a click places the caret only after the focus event.
  function onFocus(e) {
    setTimeout(() => startEditing(e.target))
  }

  function onInput(e) {
    checked.value = false
    draft.value = e.target.value
    set(readNumber(kind, draft.value))
  }

  function onBlur() {
    plain.value = false
    redraw()
    const check = () => { checked.value = true }
    // Leaving by a click on a button: the error waits, or it would move the button away.
    if (document.querySelector('button:active')) addEventListener('mouseup', () => setTimeout(check), { once: true })
    else check()
  }

  watch(locale, () => {
    if (!plain.value) redraw()
  })

  return {
    display,
    unclear,
    onFocus,
    onBeforeinput: (e) => startEditing(e.target), // a key faster than the timer
    onInput,
    onBlur,
  }
}
