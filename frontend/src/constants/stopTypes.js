// Trip stop types — single source of truth for value, label, icon and tint.
// Values must match the backend's allowed placeType values (lowercase).
export const DEFAULT_STOP_TYPE = 'other'

export const STOP_TYPES = [
  { value: 'living',   label: 'Living',   icon: '🏨', tint: 'rgba(201,169,110,0.12)' },
  { value: 'moving',   label: 'Moving',   icon: '🚗', tint: 'rgba(59,130,246,0.1)' },
  { value: 'food',     label: 'Food',     icon: '🍜', tint: 'rgba(120,160,80,0.12)' },
  { value: 'shopping', label: 'Shopping', icon: '🛍️', tint: 'rgba(236,72,153,0.1)' },
  { value: 'other',    label: 'Other',    icon: '📍', tint: 'rgba(148,163,184,0.15)' },
]

const OTHER = STOP_TYPES.find(t => t.value === DEFAULT_STOP_TYPE)

// Returns the matching stop type, or the 'other' entry for unknown/missing values.
export function getStopType(value) {
  return STOP_TYPES.find(t => t.value === value) || OTHER
}
