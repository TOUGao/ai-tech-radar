<template>
  <div class="relative w-full">
    <div class="flex items-center bg-zinc-900 border border-zinc-700 rounded-lg px-4 py-3 
                focus-within:border-radar-500 focus-within:ring-1 focus-within:ring-radar-500/30 transition-all">
      <span class="text-zinc-500 mr-3 text-lg">🔍</span>
      <input
        v-model="model"
        type="text"
        placeholder="搜索模型、论文、项目…  (如 GPT-4o, Llama-3, diffusion)"
        class="flex-1 bg-transparent border-none outline-none text-zinc-200 placeholder-zinc-500 text-sm font-mono"
        @input="onInput"
      />
      <span v-if="model" class="text-zinc-600 text-xs font-mono">
        {{ hitCount > 0 ? `${hitCount} 条结果` : '搜索中...' }}
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  modelValue: string
  totalElements: number
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: string): void
}>()

const model = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
})

const hitCount = computed(() => props.totalElements)

let timer: ReturnType<typeof setTimeout> | null = null
function onInput() {
  // debounce handled by useSearch's watch; keep simple
}
</script>
