<template>
  <span style="display:inline-flex;align-items:center;gap:4px;margin-left:6px;flex-shrink:0">
    <select
      v-model="targetLang"
      style="padding:2px 4px;font-size:10px;background:#18181b;border:1px solid #3f3f46;border-radius:4px;color:#a1a1aa;cursor:pointer"
    >
      <option value="zh">中文</option>
      <option value="en">English</option>
      <option value="ja">日本語</option>
      <option value="ko">한국어</option>
    </select>
    <button
      @click="doTranslate"
      :disabled="loading"
      style="padding:2px 6px;font-size:10px;background:#18181b;border:1px solid #3f3f46;border-radius:4px;color:#a1a1aa;cursor:pointer"
      :title="translated ? '切换原文/译文' : '翻译'"
    >
      {{ loading ? '⏳' : translated ? '🔄 原文' : '🌐 翻译' }}
    </button>
  </span>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { translateText } from '@/api/translate'

const props = defineProps<{ text: string; sourceLang?: string }>()
const emit = defineEmits<{
  (e: 'translated', v: string): void
  (e: 'toggle'): void
}>()

const targetLang = ref('zh')
const loading = ref(false)
const translated = ref(false)

async function doTranslate() {
  if (translated.value) {
    translated.value = false
    emit('toggle')
    return
  }
  loading.value = true
  const result = await translateText(props.text, props.sourceLang || 'auto', targetLang.value)
  loading.value = false
  if (result !== props.text) {
    translated.value = true
    emit('translated', result)
  }
}
</script>
