import { computed, ref, watch } from 'vue'
import { locale } from '@/i18n'
import { editNumber, numberText } from '@/utils/numberText'

// Text input for the savings amounts, see utils/numberText for the rules of each `kind`.
// Unlike useAmountInput, an edit that is not clearly a number is refused: the field keeps
// what it had and `refused` stays true until the next edit that is accepted.
export function useNumberInput({ kind, get, set }) {
  const draft = ref(null) // text while focused, otherwise null
  const refused = ref(false)

  const display = computed(() => draft.value ?? numberText(kind, get()))

  let selection = null // where the next input event puts its text

  function apply(el, edit) {
    const result = editNumber(kind, edit)
    refused.value = !result
    if (result) {
      draft.value = result.text
      set(result.value)
    }
    // Written directly too: when the draft does not change, Vue leaves the typed text in place.
    el.value = display.value
    const caret = result ? result.caret : edit.before.length
    if (document.activeElement === el) el.setSelectionRange(caret, caret)
  }

  const around = ({ value, selectionStart, selectionEnd }) =>
    ({ before: value.slice(0, selectionStart), after: value.slice(selectionEnd) })

  function onBeforeinput(e) {
    selection = around(e.target)
  }

  function onInput(e) {
    const el = e.target
    const text = el.value
    if (/^(delete|history)/.test(e.inputType)) {
      const { before, after } = around(el)
      apply(el, { before, inserted: '', after })
      // Deleting forward over a separator must not get stuck in front of it.
      if (e.inputType === 'deleteContentForward' && /[.,]/.test(el.value[el.selectionStart]) && kind === 'whole') {
        el.setSelectionRange(el.selectionStart + 1, el.selectionStart + 1)
      }
    } else {
      // Without a known position the browser filled in the whole field.
      const { before, after } = selection || { before: '', after: '' }
      const inserted = text.slice(before.length, text.length - after.length)
      apply(el, { before, inserted, after, pasted: !selection || inserted.length > 1 })
    }
    selection = null
  }

  // The clipboard's own text: the browser would join several lines into one number.
  function onPaste(e) {
    e.preventDefault()
    apply(e.target, { ...around(e.target), inserted: e.clipboardData.getData('text'), pasted: true })
  }

  // Dropped text replaces the whole field.
  function onDrop(e) {
    e.preventDefault()
    apply(e.target, { before: '', inserted: e.dataTransfer.getData('text'), after: '', pasted: true })
  }

  const redraw = () => { draft.value = numberText(kind, get()) }

  watch(locale, () => {
    if (draft.value !== null) redraw()
  })

  return {
    display,
    refused,
    listeners: {
      focus: redraw,
      blur: () => { draft.value = null },
      beforeinput: onBeforeinput,
      input: onInput,
      paste: onPaste,
      drop: onDrop,
    },
  }
}
