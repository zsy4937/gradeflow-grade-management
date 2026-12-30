<script setup>
import { toasts, removeToast } from '../utils/toast'
import AppIcon from './AppIcon.vue'

const iconOf = (type) => (type === 'success' ? 'check' : type === 'error' ? 'warn' : 'info')
</script>

<template>
  <Teleport to="body">
    <div class="toast-stack" aria-live="polite">
      <TransitionGroup name="toast">
        <div v-for="item in toasts" :key="item.id" class="toast-item" :class="`toast-${item.type}`" role="status">
          <span class="toast-icon"><AppIcon :name="iconOf(item.type)" :size="17" :stroke-width="2.2" /></span>
          <span class="toast-message">{{ item.message }}</span>
          <button class="toast-close" type="button" aria-label="关闭提示" @click="removeToast(item.id)">
            <AppIcon name="x" :size="15" />
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>
