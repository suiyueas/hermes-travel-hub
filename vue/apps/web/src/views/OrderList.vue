<template>
  <div class="order-list-page">
    <header class="page-head">
      <div class="head-label"><span class="label-line" /><span class="label-text">MY ORDERS</span></div>
      <div class="head-row">
        <div>
          <h1 class="page-title">{{ t('page.orderList') }}</h1>
          <p class="page-desc">模拟下单与支付流程演示</p>
        </div>
        <button class="create-btn" @click="showCreate = true">+ 模拟下单</button>
      </div>
    </header>

    <div v-loading="loading">
      <div v-if="orders.length" class="order-grid">
        <div v-for="order in orders" :key="order.id" class="order-card">
          <div class="card-top">
            <span class="order-no">{{ order.orderNo }}</span>
            <span class="status-badge" :class="order.status">{{ statusLabel(order.status) }}</span>
          </div>
          <h3 class="product-name">{{ order.productName }}</h3>
          <div class="card-meta">
            <span>{{ typeLabel(order.orderType) }}</span>
            <span>{{ formatTime(order.createdAt) }}</span>
          </div>
          <div class="card-bottom">
            <strong class="amount">¥{{ Number(order.amount || 0).toFixed(2) }}</strong>
            <router-link class="detail-link" :to="`/orders/${order.orderNo}`">查看详情 →</router-link>
          </div>
        </div>
      </div>

      <div v-else-if="!loading" class="empty-state">
        <h2>{{ t('page.orderEmpty') }}</h2>
        <p>点击右上角「模拟下单」体验完整交易闭环</p>
      </div>
    </div>

    <el-dialog v-model="showCreate" title="模拟下单" width="420px">
      <el-form label-width="84px">
        <el-form-item label="产品名称">
          <el-input v-model="form.productName" placeholder="例如：故宫门票" />
        </el-form-item>
        <el-form-item label="订单类型">
          <el-select v-model="form.orderType" style="width: 100%">
            <el-option label="门票" value="ticket" />
            <el-option label="酒店" value="hotel" />
            <el-option label="餐饮" value="restaurant" />
            <el-option label="订阅套餐" value="subscription" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额">
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreate">创建订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, onMounted } from 'vue'
import { getOrders, createOrder } from '@tourist/api/order'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const loading = ref(false)
const orders = ref([])
const showCreate = ref(false)
const submitting = ref(false)
const form = ref({ productName: '', orderType: 'ticket', amount: 60 })

const statusLabels = { pending: '待支付', paid: '已支付', completed: '已核销', cancelled: '已取消', refunded: '已退款' }
function statusLabel(s) { return statusLabels[s] || s }
const typeLabels = { ticket: '门票', hotel: '酒店', restaurant: '餐饮', subscription: '订阅套餐' }
function typeLabel(t) { return typeLabels[t] || t }
function formatTime(val) { return val ? String(val).replace('T', ' ').slice(0, 16) : '' }

async function load() {
  loading.value = true
  try {
    const res = await getOrders({ pageNum: 1, pageSize: 50 })
    orders.value = res.data?.rows || []
  } catch { /* ignore */ } finally { loading.value = false }
}

onMounted(load)

async function handleCreate() {
  if (!form.value.productName.trim()) {
    ElMessage.warning('请输入产品名称')
    return
  }
  submitting.value = true
  try {
    await createOrder({
      productName: form.value.productName.trim(),
      orderType: form.value.orderType,
      amount: form.value.amount
    })
    ElMessage.success('订单已创建，可在详情中模拟支付')
    showCreate.value = false
    form.value.productName = ''
    await load()
  } catch (e) {
    ElMessage.error(e?.message || '创建失败')
  } finally { submitting.value = false }
}
</script>

<style scoped>
.order-list-page { --c-bg: #FAF6F1; --c-text: #0D0B09; --c-sub: #8A817B; --c-accent: #C8553D; --c-border: rgba(13,11,9,.08); min-height: 70vh; padding: 40px 24px 64px; background: var(--c-bg); color: var(--c-text); }
.page-head { max-width: 1000px; margin: 0 auto 24px; }
.head-label { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.label-line { width: 26px; height: 2px; background: var(--c-accent); }
.label-text { font-size: 11px; letter-spacing: 2px; color: var(--c-sub); font-weight: 600; }
.head-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.page-title { font-size: 32px; margin: 0 0 6px; }
.page-desc { margin: 0; color: var(--c-sub); font-size: 14px; }
.create-btn { padding: 10px 20px; border: none; border-radius: 100px; background: var(--c-accent); color: #fff; font-size: 14px; cursor: pointer; }
.order-grid { max-width: 1000px; margin: 0 auto; display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.order-card { padding: 18px 20px; border: 1px solid var(--c-border); border-radius: 14px; background: #fff; }
.card-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 14px; }
.order-no { font-size: 11px; color: var(--c-sub); word-break: break-all; }
.status-badge { padding: 3px 10px; border-radius: 100px; font-size: 11px; background: rgba(212,133,106,.14); color: #C8553D; white-space: nowrap; }
.status-badge.paid, .status-badge.completed { background: rgba(72,150,110,.14); color: #3F8B60; }
.product-name { margin: 0 0 10px; font-size: 16px; }
.card-meta { display: flex; justify-content: space-between; font-size: 12px; color: var(--c-sub); margin-bottom: 14px; }
.card-bottom { display: flex; align-items: center; justify-content: space-between; padding-top: 12px; border-top: 1px solid var(--c-border); }
.amount { color: var(--c-accent); font-size: 18px; }
.detail-link { font-size: 13px; color: var(--c-accent); text-decoration: none; }
.empty-state { max-width: 1000px; margin: 0 auto; padding: 70px 20px; text-align: center; color: var(--c-sub); }
.empty-state h2 { color: var(--c-text); }
@media (max-width: 640px) { .page-title { font-size: 26px; } .head-row { flex-direction: column; align-items: flex-start; } }
</style>
