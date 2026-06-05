<template>
  <div class="flex items-center gap-1 bg-zinc-900 border border-zinc-700 rounded-lg p-1">
    <button
      v-for="opt in options"
      :key="opt.value"
      :class="[
        'px-3 py-1.5 text-xs font-medium rounded-md transition-all',
        modelValue === opt.value
          ? 'bg-radar-600 text-white shadow-sm'
          : 'text-zinc-500 hover:text-zinc-300'
      ]"
      @click="$emit('update:modelValue', opt.value)"
    >
      {{ opt.label }}
    </button>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: string
}>()

defineEmits<{
  (e: 'update:modelValue', val: string): void
}>()

const options = [
  { value: 'latest', label: '🕐 最新' },
  { value: 'hot', label: '🔥 热度' },
]
</script>
