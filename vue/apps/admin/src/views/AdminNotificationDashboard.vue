<template>
  <div class="admin-dashboard">
    <div class="page-toolbar"><h2>通知数据看板</h2></div>
    <div class="stat-cards">
      <div class="stat-card"><div class="stat-num">{{ dash.totalSent || 0 }}</div><div class="stat-label">总发送任务</div></div>
      <div class="stat-card"><div class="stat-num">{{ dash.pendingCount || 0 }}</div><div class="stat-label">待发送</div></div>
      <div class="stat-card"><div class="stat-num">{{ dash.totalReach || 0 }}</div><div class="stat-label">累计触达用户</div></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getDashboard } from '@tourist/api/notification'
const dash = ref({})
onMounted(async () => { try { const res = await getDashboard(); if(res.data) dash.value = res.data } catch(e){} })
</script>

<style scoped>
.admin-dashboard { padding: 20px; }
.page-toolbar { margin-bottom: 20px; }
.page-toolbar h2 { margin: 0; font-size: 20px; }
.stat-cards { display: flex; gap: 16px; flex-wrap: wrap; }
.stat-card { background: #fff; border-radius: 12px; padding: 24px 32px; min-width: 180px; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }
.stat-num { font-size: 32px; font-weight: 700; color: #C8553D; }
.stat-label { font-size: 14px; color: #8A8580; margin-top: 4px; }
</style>
