import { ref, watch } from 'vue'
import client from '@/api/client'
import type { Article, PagedResponse, SearchRequest } from '@/api/types'

export function useSearch() {
  const keyword = ref('')
  const resourceType = ref<string | null>(null)
  const techFields = ref<string[]>([])
  const sortBy = ref<'latest' | 'hot'>('latest')
  const page = ref(0)
  const size = ref(20)

  const articles = ref<Article[]>([])
  const totalElements = ref(0)
  const totalPages = ref(0)
  const hasNext = ref(false)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function doSearch(resetPage = true) {
    if (resetPage) page.value = 0
    loading.value = true
    error.value = null

    try {
      const body: SearchRequest = {
        keyword: keyword.value,
        resourceType: resourceType.value,
        techFields: techFields.value,
        sortBy: sortBy.value,
        page: page.value,
        size: size.value,
      }

      const { data } = await client.post<PagedResponse<Article>>('/search', body)

      if (resetPage) {
        articles.value = data.content
      } else {
        articles.value.push(...data.content)
      }
      totalElements.value = data.totalElements
      totalPages.value = data.totalPages
      hasNext.value = data.hasNext
    } catch (e: any) {
      error.value = e?.message || '搜索请求失败'
    } finally {
      loading.value = false
    }
  }

  async function loadMore() {
    if (loading.value || !hasNext.value) return
    page.value++
    await doSearch(false)
  }

  // 筛选条件变化时自动重新搜索
  watch([keyword, resourceType, techFields, sortBy], () => {
    doSearch(true)
  })

  return {
    keyword,
    resourceType,
    techFields,
    sortBy,
    page,
    articles,
    totalElements,
    totalPages,
    hasNext,
    loading,
    error,
    doSearch,
    loadMore,
  }
}
