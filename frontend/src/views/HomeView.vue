<template>
  <div class="max-w-5xl mx-auto px-4 py-6">
    <!-- 搜索栏 -->
    <div class="mb-5">
      <SearchBar v-model="keyword" :total-elements="totalElements" />
    </div>

    <!-- 筛选面板 -->
    <div class="grid grid-cols-1 lg:grid-cols-4 gap-6">
      <!-- 侧栏：筛选器 -->
      <aside class="lg:col-span-1 space-y-4">
        <TagFilter v-model="resourceType" v-model:tech-fields="techFields" />
        <SortToggle v-model="sortBy" />
      </aside>

      <!-- 主区域：结果列表 -->
      <section class="lg:col-span-3">
        <!-- 错误提示 -->
        <div v-if="error" class="mb-4 p-3 bg-red-900/30 border border-red-800 rounded-lg text-sm text-red-400">
          {{ error }}
        </div>

        <NewsList
          :articles="articles"
          :loading="loading"
          :has-next="hasNext"
          :total-elements="totalElements"
          @load-more="loadMore"
        />
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import SearchBar from '@/components/SearchBar.vue'
import TagFilter from '@/components/TagFilter.vue'
import SortToggle from '@/components/SortToggle.vue'
import NewsList from '@/components/NewsList.vue'
import { useSearch } from '@/composables/useSearch'

const {
  keyword,
  resourceType,
  techFields,
  sortBy,
  articles,
  totalElements,
  hasNext,
  loading,
  error,
  loadMore,
} = useSearch()
</script>
