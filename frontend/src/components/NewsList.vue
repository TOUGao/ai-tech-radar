<template>
  <div>
    <!-- 加载态 -->
    <div v-if="loading && articles.length === 0" class="space-y-2 py-8">
      <div v-for="n in 5" :key="n" class="animate-pulse flex items-start gap-3 px-4 py-3">
        <div class="w-5 h-5 bg-zinc-800 rounded" />
        <div class="flex-1 space-y-2">
          <div class="h-4 bg-zinc-800 rounded w-3/4" />
          <div class="h-3 bg-zinc-800 rounded w-1/2" />
        </div>
      </div>
    </div>

    <!-- 列表 -->
    <NewsCard
      v-for="article in articles"
      :key="article.id"
      :article="article"
    />

    <!-- 空态 -->
    <div v-if="!loading && articles.length === 0" class="py-16 text-center">
      <div class="text-4xl mb-4">🔎</div>
      <div class="text-zinc-500 text-sm">暂无结果</div>
      <div class="text-zinc-600 text-xs mt-1">尝试调整筛选条件或关键词</div>
    </div>

    <!-- 加载更多 -->
    <div v-if="hasNext" class="py-6 text-center">
      <button
        :disabled="loading"
        class="px-6 py-2 text-sm text-zinc-400 bg-zinc-900 border border-zinc-700 rounded-lg 
               hover:text-white hover:border-zinc-500 disabled:opacity-50 transition-colors"
        @click="$emit('loadMore')"
      >
        {{ loading ? '加载中...' : '加载更多' }}
      </button>
    </div>

    <!-- 结果计数 -->
    <div v-if="totalElements > 0" class="py-3 text-center text-xs text-zinc-600">
      共 {{ totalElements }} 条结果
    </div>
  </div>
</template>

<script setup lang="ts">
import NewsCard from './NewsCard.vue'
import type { Article } from '@/api/types'

defineProps<{
  articles: Article[]
  loading: boolean
  hasNext: boolean
  totalElements: number
}>()

defineEmits<{
  (e: 'loadMore'): void
}>()
</script>
