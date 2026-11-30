<template>
  <section v-if="sections.length" class="info-card detail-sections reveal-up">
    <h2 class="card-title">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/>
        <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>
      </svg>
      详细介绍
    </h2>
    <div class="section-list">
      <div v-for="(section, index) in sections" :key="index" class="detail-section">
        <h3 class="section-title">
          <span class="section-index">{{ String(index + 1).padStart(2, '0') }}</span>
          {{ section.title }}
        </h3>
        <p class="section-body">{{ section.body }}</p>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  detail: { type: [String, null], default: '' }
})

const sections = computed(() => {
  if (!props.detail) return []
  try {
    const parsed = JSON.parse(props.detail)
    if (!Array.isArray(parsed)) return []
    return parsed
      .map(item => ({ title: String(item?.title || ''), body: String(item?.body || '') }))
      .filter(item => item.title || item.body)
  } catch {
    return []
  }
})
</script>

<style scoped>
.detail-sections { margin-bottom: 18px; }
.card-title { display: flex; align-items: center; gap: 8px; }
.section-list { display: flex; flex-direction: column; gap: 16px; margin-top: 8px; }
.detail-section { padding-left: 14px; border-left: 2px solid rgba(231,111,81,.25); }
.section-title {
  display: flex; align-items: center; gap: 8px; margin: 0 0 6px;
  font-family: var(--font-display, serif); font-size: 16px; font-weight: 700; color: var(--c-text, #2d2a26);
}
.section-index { font-size: 12px; font-weight: 600; color: #E76F51; letter-spacing: .5px; }
.section-body {
  margin: 0; font-family: var(--font-body, sans-serif); font-size: 14px;
  line-height: 1.85; color: var(--c-text2, #5f5a54); white-space: pre-wrap;
}
@media (max-width: 768px) {
  .section-body { font-size: 13px; }
}
</style>
