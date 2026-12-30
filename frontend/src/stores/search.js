import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/api/axios'
import { SEARCH_TYPE } from '@/constants/features'

export const useSearchStore = defineStore('search', () => {
  const results = ref([])
  const count = ref(0)
  const loading = ref(false)
  const error = ref(null) // i18n key, translated where it is shown

  async function search(q, type = SEARCH_TYPE) {
    if (!q || q.trim().length < 2) { results.value = []; count.value = 0; return }
    loading.value = true
    error.value = null
    try {
      const { data } = await api.get('/search', { params: { q: q.trim(), type } })
      results.value = data.results
      count.value = data.count ?? 0
    } catch {
      error.value = 'search.failed'
      results.value = []
      count.value = 0
    } finally {
      loading.value = false
    }
  }

  function clear() { results.value = []; count.value = 0; error.value = null }

  return { results, count, loading, error, search, clear }
})
