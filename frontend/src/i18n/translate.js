import { formatNumber } from './format.js'

const FALLBACK = 'en'

export function createTranslator(messages, getLocale) {
  const lookup = (loc, key) => key.split('.').reduce(
    (node, part) => (node && Object.hasOwn(node, part) ? node[part] : undefined),
    messages[loc],
  )

  // An entry is a string, or { one, other } chosen by params.count.
  function resolve(entry, params) {
    if (entry && typeof entry === 'object') {
      entry = params.count === 1 ? entry.one : entry.other
    }
    return typeof entry === 'string' ? entry : ''
  }

  // Active language → English → the key itself.
  function t(key, params = {}) {
    const loc = getLocale()
    const text = resolve(lookup(loc, key), params) || resolve(lookup(FALLBACK, key), params) || key
    return text.replace(/\{(\w+)\}/g, (placeholder, name) => {
      const value = params[name]
      if (value == null) return placeholder
      return typeof value === 'number' ? formatNumber(value, {}, loc) : String(value)
    })
  }

  // Lists fall back to English item by item.
  function tList(key) {
    const active = lookup(getLocale(), key) || []
    const fallback = lookup(FALLBACK, key) || []
    return Array.from(
      { length: Math.max(active.length, fallback.length) },
      (_, i) => active[i] || fallback[i],
    )
  }

  return { t, tList }
}
