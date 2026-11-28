<template>
  <div class="order-detail-page">
    <header class="page-head">
      <div class="head-top">
        <button class="back-btn" @click="router.back()" title="返回">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
        </button>
        <div class="head-label">
          <span class="label-line"></span>
          <span class="label-text">ORDER DETAIL</span>
        </div>
      </div>
      <h1 class="page-title">订单详情</h1>
    </header>

    <div class="order-card">
      <div class="order-status">
        <div class="status-icon">✓</div>
        <div>
          <h2>支付成功</h2>
          <p>您的订单已完成支付</p>
        </div>
      </div>

      <div class="order-meta">
        <div class="meta-row">
          <span class="meta-label">订单编号</span>
          <strong class="meta-value">{{ orderNo }}</strong>
        </div>
        <div class="meta-row">
          <span class="meta-label">订单状态</span>
          <strong class="meta-value">已支付</strong>
        </div>
      </div>

      <p class="order-tip">订单明细接口正在接入中，当前展示通知中的订单信息。</p>

      <div class="order-actions">
        <button class="primary-btn" @click="router.push('/profile')">前往个人中心</button>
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
const orderNo = computed(() => route.params.orderNo || '-')
</script>

<style scoped>
.order-detail-page {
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

.page-head { max-width: 720px; margin: 0 auto 28px; }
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

.order-card {
  max-width: 720px; margin: 0 auto; background: var(--c-surface);
  border: 1px solid var(--c-border); border-radius: 16px; padding: 28px 32px;
}
.order-status { display: flex; align-items: center; gap: 16px; padding-bottom: 24px; border-bottom: 1px solid var(--c-border); }
.status-icon {
  width: 44px; height: 44px; border-radius: 50%; background: rgba(72, 150, 110, 0.12);
  color: #3F8B60; display: grid; place-items: center; font-size: 22px; font-weight: 700;
}
.order-status h2 { margin: 0 0 4px; font-size: 20px; }
.order-status p { margin: 0; font-size: 13px; color: var(--c-sub); }

.order-meta { padding: 20px 0; }
.meta-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; font-size: 14px; }
.meta-label { color: var(--c-sub); }
.meta-value { font-weight: 600; word-break: break-all; text-align: right; }
.order-tip { font-size: 13px; color: var(--c-sub); margin: 0 0 24px; }

.order-actions { display: flex; gap: 12px; flex-wrap: wrap; }
.primary-btn, .ghost-btn {
  padding: 10px 22px; border-radius: 100px; font-size: 14px; cursor: pointer; border: 1px solid transparent;
}
.primary-btn { background: var(--c-text); color: #fff; }
.ghost-btn { background: transparent; border-color: var(--c-border); color: var(--c-text); }
.primary-btn:hover { background: var(--c-accent); }
.ghost-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }

@media (max-width: 640px) {
  .order-card { padding: 22px 20px; }
  .page-title { font-size: 26px; }
}
</style>
