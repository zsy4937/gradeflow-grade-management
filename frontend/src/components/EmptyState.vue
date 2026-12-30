<script setup>
import AppIcon from './AppIcon.vue'
defineProps({
  icon: { type: String, default: 'fileText' },
  title: { type: String, default: '暂无数据' },
  description: { type: String, default: '这里还没有可展示的内容' },
  compact: Boolean,
})
</script>
<template>
  <div class="empty-state" :class="{ compact }">
    <div class="empty-art"><AppIcon :name="icon" :size="compact ? 24 : 30" /></div>
    <strong>{{ title }}</strong>
    <p>{{ description }}</p>
    <slot />
  </div>
</template>
