import { reactive } from 'vue'

export const toasts = reactive([])
let seed = 0

export function notify(message, type = 'success', duration) {
  if (!message) return
  const entry = { id: ++seed, message: String(message), type }
  toasts.push(entry)
  const timeout = duration ?? (type === 'error' ? 5000 : 3200)
  window.setTimeout(() => removeToast(entry.id), timeout)
}

export function removeToast(id) {
  const index = toasts.findIndex((item) => item.id === id)
  if (index >= 0) toasts.splice(index, 1)
}

export const toast = {
  success: (message) => notify(message, 'success'),
  error: (message) => notify(message, 'error'),
  info: (message) => notify(message, 'info'),
}
