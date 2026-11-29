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
      <h1 class="page-title">{{ t('page.orderDetail') }}</h1>
    </header>

    <div v-loading="loading" class="order-card">
      <template v-if="order">
        <div class="order-status" :class="order.status">
          <div class="status-icon">{{ statusInfo.icon }}</div>
          <div>
            <h2>{{ statusInfo.title }}</h2>
            <p>{{ statusInfo.desc }}</p>
          </div>
        </div>

        <div class="order-meta">
          <div class="meta-row">
            <span class="meta-label">订单编号</span>
            <strong class="meta-value">{{ order.orderNo }}</strong>
          </div>
          <div class="meta-row">
            <span class="meta-label">商品名称</span>
            <strong class="meta-value">{{ order.productName }}</strong>
          </div>
          <div class="meta-row">
            <span class="meta-label">订单类型</span>
            <strong class="meta-value">{{ typeLabel(order.orderType) }}</strong>
          </div>
          <div class="meta-row">
            <span class="meta-label">订单金额</span>
            <strong class="meta-value amount">¥{{ Number(order.amount || 0).toFixed(2) }}</strong>
          </div>
          <div class="meta-row" v-if="order.paymentMethod">
            <span class="meta-label">支付方式</span>
            <strong class="meta-value">{{ order.paymentMethod === 'mock' ? '模拟支付' : order.paymentMethod }}</strong>
          </div>
          <div class="meta-row" v-if="order.paymentId">
            <span class="meta-label">支付流水号</span>
            <strong class="meta-value">{{ order.paymentId }}</strong>
          </div>
          <div class="meta-row">
            <span class="meta-label">下单时间</span>
            <strong class="meta-value">{{ formatTime(order.createdAt) }}</strong>
          </div>
          <div class="meta-row" v-if="order.paidAt">
            <span class="meta-label">支付时间</span>
            <strong class="meta-value">{{ formatTime(order.paidAt) }}</strong>
          </div>
        </div>

        <p class="order-tip">本订单为演示用途的模拟交易，不涉及真实支付与退款。</p>

        <div class="order-actions">
          <button v-if="order.status === 'pending'" class="primary-btn" @click="handlePay">模拟支付</button>
          <button v-if="order.status === 'pending'" class="ghost-btn" @click="handleCancel">取消订单</button>
          <button class="ghost-btn" @click="router.push('/orders')">我的订单</button>
        </div>
      </template>

      <div v-else-if="!loading" class="order-empty">
        <h2>{{ t('page.notFound') }}</h2>
        <button class="primary-btn" @click="router.push('/orders')">返回我的订单</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrderByNo, mockPay, cancelOrder } from '@tourist/api/order'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const order = ref(null)
const orderNo = computed(() => route.params.orderNo)

const statusInfo = computed(() => ({
  pending: { title: '待支付', desc: '订单已创建，等待支付', icon: '!' },
  paid: { title: '支付成功', desc: '订单已完成模拟支付，等待核销', icon: '✓' },
  completed: { title: '已核销', desc: '订单已完成核销', icon: '✓' },
  cancelled: { title: '已取消', desc: '订单已取消', icon: '×' }
}[order.value?.status] || { title: '订单状态未知', desc: '', icon: '?' }))

const typeLabels = { ticket: '门票', hotel: '酒店', restaurant: '餐饮', subscription: '订阅套餐' }
function typeLabel(type) { return typeLabels[type] || type || '其他' }

function formatTime(val) {
  if (!val) return '-'
  return String(val).replace('T', ' ').slice(0, 19)
}

async function load() {
  if (!orderNo.value) return
  loading.value = true
  try {
    const res = await getOrderByNo(orderNo.value)
    order.value = res.data || null
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

watch(orderNo, load, { immediate: true })

async function handlePay() {
  try {
    const res = await mockPay(order.value.orderNo)
    order.value = res.data
    ElMessage.success('模拟支付成功')
  } catch (e) {
    ElMessage.error(e?.message || '支付失败')
  }
}

async function handleCancel() {
  try {
    const res = await cancelOrder(order.value.id)
    order.value = res.data
    ElMessage.success('订单已取消')
  } catch (e) {
    ElMessage.error(e?.message || '取消失败')
  }
}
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
.order-status.pending .status-icon { background: rgba(212, 133, 106, .16); color: #D4856A; }
.order-status.cancelled .status-icon { background: rgba(138, 129, 123, .14); color: #8A817B; }
.order-status h2 { margin: 0 0 4px; font-size: 20px; }
.order-status p { margin: 0; font-size: 13px; color: var(--c-sub); }

.order-meta { padding: 20px 0; }
.meta-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; font-size: 14px; gap: 16px; }
.meta-label { color: var(--c-sub); flex: none; }
.meta-value { font-weight: 600; word-break: break-all; text-align: right; }
.meta-value.amount { color: var(--c-accent); font-size: 17px; }
.order-tip { font-size: 13px; color: var(--c-sub); margin: 0 0 24px; }

.order-actions { display: flex; gap: 12px; flex-wrap: wrap; }
.primary-btn, .ghost-btn {
  padding: 10px 22px; border-radius: 100px; font-size: 14px; cursor: pointer; border: 1px solid transparent;
}
.primary-btn { background: var(--c-text); color: #fff; }
.ghost-btn { background: transparent; border-color: var(--c-border); color: var(--c-text); }
.primary-btn:hover { background: var(--c-accent); }
.ghost-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }
.order-empty { text-align: center; padding: 48px 0; color: var(--c-sub); }
.order-empty h2 { color: var(--c-text); font-size: 18px; }

@media (max-width: 640px) {
  .order-card { padding: 22px 20px; }
  .page-title { font-size: 26px; }
}
</style>
