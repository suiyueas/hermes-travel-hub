<template>
  <section v-if="summary?.highlights?.length" class="summary-card">
    <div class="summary-head">
      <div class="summary-title">
        <span class="summary-icon">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
          </svg>
        </span>
        <h3>大家说</h3>
        <span class="summary-count">基于 {{ summary.reviewCount }} 条真实点评</span>
      </div>
      <span v-if="summary.averageRating" class="summary-rating">{{ summary.averageRating }} 分</span>
    </div>

    <ul class="summary-list">
      <li v-for="(item, idx) in summary.highlights" :key="idx" class="summary-item">
        <span class="summary-dot" />
        <div class="summary-body">
          <strong class="summary-point">{{ item.text }}</strong>
          <blockquote class="summary-quote">“{{ item.quote }}”</blockquote>
          <span class="summary-source">
            来自 @{{ item.username }} · {{ item.rating }} 星
            <span v-if="item.reviewId" class="source-tag">#{{ item.reviewId }}</span>
          </span>
        </div>
      </li>
    </ul>
    <p class="summary-note">摘要由已通过审核的点评归纳生成，点击引用编号可在点评区找到原文。</p>
  </section>
</template>

<script setup>
import { ref, watch } from 'vue'
import { getReviewSummary } from '@tourist/api/review'

const props = defineProps({
  contentType: { type: String, required: true },
  contentId: { type: [String, Number], required: true }
})

const summary = ref(null)

async function load() {
  if (!props.contentId) return
  try {
    const res = await getReviewSummary(props.contentType, props.contentId)
    summary.value = res.data || null
  } catch {
    // 无点评或接口异常时不展示卡片
    summary.value = null
  }
}

watch(() => [props.contentType, props.contentId], load, { immediate: true })
</script>

<style scoped>
.summary-card {
  margin: 0 0 18px;
  padding: 20px 22px;
  border-radius: 16px;
  background: linear-gradient(135deg, #fbf8f3 0%, #f6f2ea 100%);
  border: 1px solid rgba(13, 11, 9, .06);
}
.summary-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.summary-title { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.summary-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 30px; height: 30px; border-radius: 9px; background: #fff; color: #C8553D;
}
.summary-title h3 { margin: 0; font-size: 17px; color: #1A1614; }
.summary-count { font-size: 12px; color: #9A9590; }
.summary-rating {
  padding: 4px 10px; border-radius: 100px; background: #fff; color: #C8553D;
  font-size: 13px; font-weight: 600; white-space: nowrap;
}
.summary-list { list-style: none; margin: 0; padding: 0; display: grid; gap: 12px; }
.summary-item { display: flex; gap: 10px; }
.summary-dot {
  flex: none; width: 7px; height: 7px; margin-top: 7px; border-radius: 50%; background: #D4856A;
}
.summary-body { min-width: 0; }
.summary-point { display: block; font-size: 14px; color: #1A1614; }
.summary-quote {
  margin: 4px 0 3px; padding-left: 10px; border-left: 2px solid rgba(212, 133, 106, .45);
  font-size: 13px; line-height: 1.6; color: #5A5550;
}
.summary-source { font-size: 11px; color: #9A9590; }
.source-tag { margin-left: 6px; color: #C8553D; }
.summary-note { margin: 14px 0 0; font-size: 11px; color: #aaa49e; }
</style>
