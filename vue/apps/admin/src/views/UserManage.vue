<template>
  <div class="user-manage">
    <div class="page-header"><div class="header-left"><h2 class="page-title">用户管理</h2><span class="page-subtitle">共 {{ total }} 位用户</span></div></div>
    <div class="filter-bar"><div class="search-box"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg><input v-model="keyword" placeholder="搜索用户名或邮箱..." @keyup.enter="search" /></div><button class="btn-search" @click="search">搜索</button></div>
    <div class="table-wrapper"><table class="data-table"><thead><tr><th style="width:60px">ID</th><th style="width:160px">用户名</th><th style="width:200px">邮箱</th><th style="width:130px">手机号</th><th style="width:80px">角色</th><th style="width:80px">会员</th><th style="width:160px">注册时间</th></tr></thead><tbody><tr v-for="row in users" :key="row.id"><td class="cell-id">#{{ row.id }}</td><td><span class="user-name">{{ row.username }}</span></td><td>{{ row.email || '-' }}</td><td>{{ row.phone || '-' }}</td><td><span class="tag" :class="row.role === 'ADMIN' ? 'tag-danger' : 'tag-default'">{{ row.role === 'ADMIN' ? '管理员' : '用户' }}</span></td><td><span class="tag" :class="row.memberLevel === 1 ? 'tag-warning' : 'tag-default'">{{ row.memberLevel === 1 ? 'VIP' : '免费' }}</span></td><td class="cell-time">{{ row.createdAt || '-' }}</td></tr><tr v-if="!loading && users.length === 0"><td colspan="7" class="empty-row">暂无用户数据</td></tr></tbody></table></div>
    <div class="pagination" v-if="total > pageSize"><button :disabled="pageNum <= 1" @click="pageNum--; fetchUsers()">上一页</button><span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span><button :disabled="pageNum >= totalPages" @click="pageNum++; fetchUsers()">下一页</button></div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@tourist/api/request'
const users = ref([]); const total = ref(0); const pageNum = ref(1); const pageSize = 20; const loading = ref(false); const keyword = ref('')
const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
const search = () => { pageNum.value = 1; fetchUsers() }
async function fetchUsers() { loading.value = true; try { const res = await request.get('/admin/users', { params: { pageNum: pageNum.value, pageSize, keyword: keyword.value || undefined } }); users.value = res.data?.rows || res.data || []; total.value = res.data?.total || users.value.length } catch {} finally { loading.value = false } }
onMounted(() => fetchUsers())
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
.user-manage { --primary: #C8553D; --accent: #F28F3B; --font-display: 'DM Serif Display','Noto Serif SC',Georgia,serif; --font-body: 'Crimson Pro','Noto Serif SC',Georgia,serif; padding-bottom: 32px; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) both; }
.page-title { font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px; position: relative; display: inline-block; }
.page-title::after { content: ''; position: absolute; bottom: -4px; left: 0; width: 48px; height: 3px; border-radius: 2px; background: linear-gradient(90deg,var(--primary),var(--accent)); }
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }
.filter-bar { display: flex; gap: 12px; margin-bottom: 20px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.1s both; }
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; background: #fff; border: 1px solid rgba(0,0,0,0.08); border-radius: 10px; padding: 10px 14px; }
.search-box:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.search-box svg { color: #8A8580; flex-shrink: 0; }
.search-box input { flex: 1; border: none; outline: none; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: transparent; }
.btn-search { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-search:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 700px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; }
.data-table td { padding: 14px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; } .cell-time { color: #8A8580; font-size: 13px; white-space: nowrap; } .user-name { font-weight: 600; } .empty-row { text-align: center; padding: 48px; color: #8A8580; }
.tag { display: inline-block; font-family: var(--font-body); font-size: 12px; font-weight: 600; padding: 3px 12px; border-radius: 100px; border: 1px solid; }
.tag-default { color: #6B6560; background: rgba(107,101,96,0.06); border-color: rgba(107,101,96,0.12); }
.tag-danger { color: #C8553D; background: rgba(200,85,61,0.06); border-color: rgba(200,85,61,0.15); }
.tag-warning { color: #B8860B; background: rgba(184,134,11,0.06); border-color: rgba(184,134,11,0.15); }
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; } .pagination button { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; } .pagination button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); } .pagination button:disabled { opacity: 0.4; cursor: not-allowed; } .page-info { font-family: var(--font-body); font-size: 14px; color: #8A8580; }
</style>