<template>
  <article class="py-4 px-4 border-b border-zinc-800/80 card-hover group">
    <div class="flex items-start gap-3">
      <!-- 来源图标 -->
      <span class="text-base mt-0.5 flex-shrink-0" :title="article.sourceType">
        {{ SOURCE_ICONS[article.sourceType] || '📌' }}
      </span>

      <div class="flex-1 min-w-0 space-y-2">
        <!-- ── 标题行 ── -->
        <div class="flex items-start justify-between gap-2">
          <h3 class="text-sm font-medium text-zinc-200 leading-snug group-hover:text-white transition-colors">
            <a :href="article.url" target="_blank" rel="noopener" class="no-underline text-inherit">
              {{ article.title }}
            </a>
          </h3>
          <span v-if="article.stars" class="text-xs text-zinc-500 font-mono flex-shrink-0 mt-0.5">
            ⭐ {{ fmtStars(article.stars) }}
          </span>
        </div>

        <!-- ── 🇨🇳 中文总结 (核心亮点) ── -->
        <div v-if="article.summaryZh" class="bg-radar-900/20 border-l-2 border-radar-500 pl-3 py-1.5 rounded-r">
          <p class="text-[12px] text-radar-100 font-medium leading-relaxed">
            {{ article.summaryZh }}
          </p>
        </div>

        <!-- ── 🇬🇧 英文摘要 ── -->
        <div
          v-if="article.summary"
          class="text-xs text-zinc-400 leading-relaxed cursor-pointer"
          :class="expanded ? '' : 'line-clamp-2'"
          @click="expanded = !expanded"
          v-html="renderedSummary"
        />

        <!-- ── 📚 词汇学习区 ── -->
        <div v-if="article.keyVocabulary && article.keyVocabulary.length > 0" class="pt-1">
          <div class="flex items-center flex-wrap gap-1.5">
            <span class="text-[10px] text-zinc-600 mr-1">📚</span>
            <span
              v-for="(v, i) in article.keyVocabulary"
              :key="i"
              class="group/vocab relative inline-flex items-center gap-1 px-1.5 py-0.5 text-[10px] 
                     bg-zinc-800/80 rounded border border-zinc-700/50 cursor-default"
            >
              <span class="text-zinc-300 font-medium">{{ v.word }}</span>
              <span class="text-zinc-500">—</span>
              <span class="text-radar-400">{{ v.translation }}</span>
              <!-- Tooltip -->
              <span class="absolute bottom-full left-1/2 -translate-x-1/2 mb-1.5 px-2 py-1 
                           text-[10px] text-zinc-200 bg-zinc-700 rounded shadow-lg
                           opacity-0 group-hover/vocab:opacity-100 transition-opacity
                           pointer-events-none whitespace-nowrap z-10">
                {{ v.context }}
              </span>
            </span>
          </div>
        </div>

        <!-- ── 元信息行 ── -->
        <div class="flex items-center flex-wrap gap-2">
          <span class="inline-block px-1.5 py-0.5 text-[10px] font-medium rounded 
                       bg-zinc-800 text-zinc-400 uppercase tracking-wide">
            {{ RESOURCE_TYPES[article.resourceType] || article.resourceType }}
          </span>
          <span
            v-for="tf in article.techFields"
            :key="tf"
            class="inline-block px-1.5 py-0.5 text-[10px] rounded bg-zinc-800/50 text-zinc-500"
          >
            {{ TECH_FIELDS[tf] || tf }}
          </span>
          <span v-if="article.authors" class="text-[10px] text-zinc-600 truncate max-w-[200px]">
            {{ article.authors }}
          </span>
          <span class="text-[10px] text-zinc-600">{{ article.sourceName }}</span>
          <span class="text-[10px] text-zinc-600 font-mono">{{ fmtTime(article.publishedAt) }}</span>
          <span class="flex items-center gap-2 ml-auto">
            <a v-if="article.sourceType === 'GITHUB'"
               :href="article.url" target="_blank" rel="noopener"
               class="text-[10px] link-underline font-mono">[GitHub]</a>
            <a v-if="article.sourceType === 'ARXIV'"
               :href="article.url" target="_blank" rel="noopener"
               class="text-[10px] link-underline font-mono">[arXiv]</a>
            <a v-if="article.sourceType === 'BLOG' || article.sourceType === 'HUGGINGFACE'"
               :href="article.url" target="_blank" rel="noopener"
               class="text-[10px] link-underline font-mono">[原文]</a>
          </span>
        </div>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Article } from '@/api/types'
import { RESOURCE_TYPES, TECH_FIELDS, SOURCE_ICONS } from '@/api/types'

const props = defineProps<{
  article: Article
}>()

const expanded = ref(false)

const renderedSummary = computed(() => {
  const text = props.article.summary || ''
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/\*\*(.+?)\*\*/g, '<strong class="text-zinc-200">$1</strong>')
    .replace(/`([^`]+)`/g, '<code class="text-radar-400 bg-zinc-800 px-0.5 rounded text-[10px]">$1</code>')
})

function fmtStars(n: number): string {
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

function fmtTime(iso: string): string {
  const d = new Date(iso)
  const now = new Date()
  const diffMs = now.getTime() - d.getTime()
  const diffH = Math.floor(diffMs / 3600000)
  if (diffH < 1) return '刚刚'
  if (diffH < 24) return `${diffH}h 前`
  const diffD = Math.floor(diffH / 24)
  if (diffD < 30) return `${diffD}d 前`
  return d.toLocaleDateString('zh-CN')
}
</script>
