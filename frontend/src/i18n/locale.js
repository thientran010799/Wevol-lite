// The active language. A module-level ref rather than a Pinia store, so stores, plain
// helpers and tests can read it without an active Pinia.
import { readonly, ref } from 'vue'

const STORAGE_KEY = 'wevol.locale'

export const LOCALES = [
  { value: 'vi', label: 'Tiếng Việt' },
  { value: 'en', label: 'English' },
]

const isLocale = (value) => LOCALES.some(l => l.value === value)

// A valid stored choice wins; otherwise follow the browser's main language.
export function pickLocale(stored, browserLanguage) {
  if (isLocale(stored)) return stored
  const language = String(browserLanguage || '').split(/[-_]/)[0].toLowerCase()
  return language === 'vi' ? 'vi' : 'en'
}

// Merely accessing localStorage can throw when storage is blocked.
function readStored() {
  try {
    return localStorage.getItem(STORAGE_KEY)
  } catch {
    return null
  }
}

function writeStored(value) {
  try {
    localStorage.setItem(STORAGE_KEY, value)
  } catch {
    // the choice lasts until the page is reloaded
  }
}

function applyLang(value) {
  if (typeof document !== 'undefined') document.documentElement.lang = value
}

const current = ref(pickLocale(
  readStored(),
  typeof navigator !== 'undefined' ? navigator.language : undefined,
))
applyLang(current.value)

export const locale = readonly(current)

// The only place that writes storage: until the user picks, the app follows the browser.
export function setLocale(value) {
  if (!isLocale(value)) return
  current.value = value
  applyLang(value)
  writeStored(value)
}
