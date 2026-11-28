<template>
  <div class="promotion-detail-page">
    <header class="page-head">
      <div class="head-top">
        <button class="back-btn" @click="router.back()" title="返回">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
        </button>
        <div class="head-label">
          <span class="label-line"></span>
          <span class="label-text">PROMOTION</span>
        </div>
      </div>
      <h1 class="page-title">{{ promotionTitle }}</h1>
    </header>

    <div class="promotion-card">
      <div class="promotion-banner">
        <span class="banner-tag">限时特惠</span>
        <h2>{{ promotionTitle }}</h2>
        <p>精选热门景点门票低至 5 折，限时抢购中。</p>
      </div>

      <div class="promotion-meta">
        <div class="meta-row">
          <span class="meta-label">活动编号</span>
          <strong class="meta-value">{{ promotionId }}</strong>
        </div>
        <div class="meta-row">
          <span class="meta-label">活动状态</span>
          <strong class="meta-value">进行中</strong>
        </div>
      </div>

      <div class="promotion-actions">
        <button class="primary-btn" @click="router.push('/spots')">去逛景点</button>
        <button class="ghost-btn" @click="router.push('/notifications')">返回通知中心</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const promotionId = computed(() => route.params.id || '-')
const promotionTitle = computed(() => {
  const map = {
    summer: '暑期特惠 5 折起'
  }
  return map[promotionId.value] || '特惠活动'
})
</script>

<style scoped>
.promotion-detail-page {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #0D0B09;
  --c-sub: #8A817B;
  --c-accent: #C8553D;
  --c-border: rgba(13, 11, 9, 0.08);
  min-height: 70vh;
  padding: 40px 24px 64px;
  background: var(--c-bg);
  color: var(--c-text);
}

.page-head { max-width: 760px; margin: 0 auto 28px; }
.head-top { display: flex; align-items: center; gap: 14px; margin-bottom: 18px; }
.back-btn {
  width: 38px; height: 38px; border: 1px solid var(--c-border); border-radius: 50%;
  background: var(--c-surface); color: var(--c-text); display: grid; place-items: center; cursor: pointer;
}
.back-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }
.head-label { display: flex; align-items: center; gap: 10px; }
.label-line { width: 26px; height: 2px; background: var(--c-accent); }
.label-text { font-size: 11px; letter-spacing: 2px; color: var(--c-sub); font-weight: 600; }
.page-title { font-size: 32px; margin: 0; font-weight: 600; letter-spacing: 1px; }

.promotion-card {
  max-width: 760px; margin: 0 auto; background: var(--c-surface);
  border: 1px solid var(--c-border); border-radius: 16px; overflow: hidden;
}
.promotion-banner {
  padding: 36px 32px; color: #fff;
  background: linear-gradient(135deg, #2A211C 0%, #7A3B2E 100%);
}
.banner-tag {
  display: inline-block; padding: 4px 12px; border-radius: 100px;
  background: rgba(255, 255, 255, 0.16); font-size: 12px; margin-bottom: 14px;
}
.promotion-banner h2 { margin: 0 0 8px; font-size: 28px; }
.promotion-banner p { margin: 0; font-size: 14px; opacity: 0.85; }

.promotion-meta { padding: 20px 32px; }
.meta-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; font-size: 14px; }
.meta-label { color: var(--c-sub); }
.meta-value { font-weight: 600; }
.promotion-actions {
  display: flex; gap: 12px; flex-wrap: wrap; padding: 0 32px 28px;
}
.primary-btn, .ghost-btn {
  padding: 10px 22px; border-radius: 100px; font-size: 14px; cursor: pointer; border: 1px solid transparent;
}
.primary-btn { background: var(--c-text); color: #fff; }
.ghost-btn { background: transparent; border-color: var(--c-border); color: var(--c-text); }
.primary-btn:hover { background: var(--c-accent); }
.ghost-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }

@media (max-width: 640px) {
  .promotion-banner { padding: 28px 20px; }
  .promotion-meta, .promotion-actions { padding-left: 20px; padding-right: 20px; }
  .page-title { font-size: 26px; }
}
</style>
