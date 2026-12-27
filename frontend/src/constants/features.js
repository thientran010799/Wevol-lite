// Feature visibility. Hiding is UI-only: data, endpoints and code are kept.
// Set a flag to true and redeploy to show the feature again.
export const FEATURES = Object.freeze({
  memories: false, // Memories nav tab, /memories routes, dashboard Memories stat + Recent Memories, memory search results
  gallery:  false, // Gallery nav tab, /gallery routes, dashboard Photos stat (albums, photos, photo upload)
})

export function isFeatureEnabled(key) {
  return FEATURES[key] === true
}

// Search scope used by the UI: trips only while memories are hidden.
export const SEARCH_TYPE = FEATURES.memories ? 'all' : 'trips'
