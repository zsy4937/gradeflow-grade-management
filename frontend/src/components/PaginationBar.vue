<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  page: { type: Number, default: 1 },
  size: { type: Number, default: 10 },
  total: { type: Number, default: 0 },
})
const emit = defineEmits(['change'])
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const from = computed(() => (props.total === 0 ? 0 : (props.page - 1) * props.size + 1))
const to = computed(() => Math.min(props.total, props.page * props.size))
const numbers = computed(() => {
  const total = pages.value
  if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1)
  const current = props.page
  const set = new Set([1, total, current - 1, current, current + 1])
  if (current <= 3) [2, 3, 4].forEach((n) => set.add(n))
  if (current >= total - 2) [total - 3, total - 2, total - 1].forEach((n) => set.add(n))
  const sorted = [...set].filter((n) => n >= 1 && n <= total).sort((a, b) => a - b)
  const result = []
  sorted.forEach((n, i) => {
    if (i > 0 && n - sorted[i - 1] > 1) result.push(`more-${n}`)
    result.push(n)
  })
  return result
})
function go(page) {
  if (page < 1 || page > pages.value || page === props.page) return
  emit('change', page)
}
</script>

<template>
  <div v-if="total > 0" class="pagination">
    <span class="pagination-info">第 {{ from }}–{{ to }} 条，共 <strong>{{ total }}</strong> 条</span>
    <div class="pagination-buttons">
      <button class="page-btn" type="button" aria-label="上一页" :disabled="page <= 1" @click="go(page - 1)">
        <AppIcon name="chevronLeft" :size="16" />
      </button>
      <template v-for="item in numbers" :key="item">
        <span v-if="typeof item === 'string'" class="page-more">···</span>
        <button
          v-else
          class="page-btn"
          :class="{ active: item === page }"
          type="button"
          :aria-current="item === page ? 'page' : undefined"
          @click="go(item)"
        >{{ item }}</button>
      </template>
      <button class="page-btn" type="button" aria-label="下一页" :disabled="page >= pages" @click="go(page + 1)">
        <AppIcon name="chevronRight" :size="16" />
      </button>
    </div>
  </div>
</template>
