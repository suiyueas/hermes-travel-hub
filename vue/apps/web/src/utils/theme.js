import { ref, watch } from 'vue'

const STORAGE_KEY = 'web.elderMode'

/** 长辈模式：放大字号、提高对比度、简化导航 */
export const elderMode = ref(typeof localStorage !== 'undefined' && localStorage.getItem(STORAGE_KEY) === '1')

export function applyElderMode(enabled) {
  if (typeof document === 'undefined') return
  document.documentElement.classList.toggle('elder-mode', enabled)
  document.documentElement.setAttribute('data-font-scale', enabled ? '1.25' : '1')
}

export function toggleElderMode() {
  elderMode.value = !elderMode.value
  localStorage.setItem(STORAGE_KEY, elderMode.value ? '1' : '0')
}

watch(elderMode, value => applyElderMode(value))
