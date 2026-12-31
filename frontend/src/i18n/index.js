// Call t(), tList() and the formatters only in a template, a computed or an event
// handler, never at module level or into a ref: that is what lets a switch update the
// screen at once.
import en from './messages/en.js'
import vi from './messages/vi.js'
import { locale } from './locale.js'
import { createTranslator } from './translate.js'

export { locale, setLocale, LOCALES } from './locale.js'
export * from './format.js'

export const { t, tList } = createTranslator({ en, vi }, () => locale.value)

// Errors carry a key, not text, so a visible message follows the language.
export function appError(key, params = {}) {
  return Object.assign(new Error(key), { i18nKey: key, i18nParams: params })
}

export function toMessage(e) {
  return e?.i18nKey
    ? { key: e.i18nKey, params: e.i18nParams }
    : { key: 'errors.generic', params: {} }
}
