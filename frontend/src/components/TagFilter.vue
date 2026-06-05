<template>
  <div class="space-y-3">
    <!-- 资源类型 -->
    <div>
      <div class="text-xs text-zinc-500 mb-2 font-medium">📦 资源类型</div>
      <div class="flex flex-wrap gap-2">
        <button
          v-for="(label, key) in RESOURCE_TYPES"
          :key="key"
          :class="modelValue === key ? 'btn-tag btn-tag-active' : 'btn-tag btn-tag-inactive'"
          @click="toggleResource(key)"
        >
          {{ label }}
        </button>
      </div>
    </div>

    <!-- 技术领域 -->
    <div>
      <div class="text-xs text-zinc-500 mb-2 font-medium">🏷️ 技术领域</div>
      <div class="flex flex-wrap gap-2">
        <button
          v-for="(label, key) in TECH_FIELDS"
          :key="key"
          :class="techFields.includes(key) ? 'btn-tag btn-tag-active' : 'btn-tag btn-tag-inactive'"
          @click="toggleField(key)"
        >
          {{ label }}
        </button>
      </div>
    </div>

    <!-- 已选提示 -->
    <div v-if="hasFilters" class="pt-1">
      <button
        class="text-xs text-radar-500 hover:text-radar-400 transition-colors"
        @click="clearAll"
      >
        清除所有筛选
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RESOURCE_TYPES, TECH_FIELDS } from '@/api/types'

const props = defineProps<{
  modelValue: string | null
  techFields: string[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: string | null): void
  (e: 'update:techFields', val: string[]): void
}>()

function toggleResource(key: string) {
  emit('update:modelValue', props.modelValue === key ? null : key)
}

function toggleField(key: string) {
  const arr = [...props.techFields]
  const idx = arr.indexOf(key)
  if (idx >= 0) arr.splice(idx, 1)
  else arr.push(key)
  emit('update:techFields', arr)
}

const hasFilters = computed(() => props.modelValue || props.techFields.length > 0)

function clearAll() {
  emit('update:modelValue', null)
  emit('update:techFields', [])
}
</script>
