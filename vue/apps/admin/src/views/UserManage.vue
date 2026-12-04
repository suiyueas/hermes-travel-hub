<template>
  <div class="user-manage">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">用户管理</h2>
        <span class="page-subtitle">共 {{ total }} 位用户</span>
      </div>
    </div>
    <div class="filter-bar">
      <div class="search-box">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="keyword" placeholder="搜索用户名、邮箱或手机号..." @keyup.enter="search" />
      </div>
      <button class="btn-search" @click="search">搜索</button>
      <button class="btn-reset" @click="resetFilter">重置</button>
    </div>
    <div class="table-wrapper">
      <table class="data-table">
        <thead><tr>
          <th style="width:56px">ID</th>
          <th style="width:64px">头像</th>
          <th style="width:130px">用户名</th>
          <th style="width:170px">邮箱</th>
          <th class="hide-sm" style="width:120px">手机号</th>
          <th style="width:70px">角色</th>
          <th style="width:64px">会员</th>
          <th style="width:76px">积分</th>
          <th style="width:76px">状态</th>
          <th class="hide-sm" style="width:130px">创意风向标</th>
          <th class="hide-sm" style="width:110px">注册时间</th>
          <th class="hide-sm" style="width:110px">更新时间</th>
          <th style="width:190px">操作</th>
        </tr></thead>
        <tbody>
          <tr v-for="row in users" :key="row.id">
            <td class="cell-id">#{{ row.id }}</td>
            <td><img v-if="getAvatar(row)" :src="getAvatar(row)" class="avatar-img" /><span v-else class="avatar-placeholder">{{ (row.username || '?').charAt(0).toUpperCase() }}</span></td>
            <td><span class="user-name">{{ row.username }}</span></td>
            <td>{{ row.email || '-' }}</td>
            <td class="hide-sm">{{ row.phone || '-' }}</td>
            <td><span class="tag" :class="row.role === 'ADMIN' ? 'tag-danger' : 'tag-default'">{{ row.role === 'ADMIN' ? '管理员' : '用户' }}</span></td>
            <td><span class="tag" :class="row.memberLevel === 1 ? 'tag-warning' : 'tag-default'">{{ row.memberLevel === 1 ? 'VIP' : '免费' }}</span></td>
            <td><span class="points-badge">{{ row.memberPoints ?? 0 }}</span></td>
            <td><span class="tag" :class="isDisabled(row) ? 'tag-danger' : 'tag-success'">{{ isDisabled(row) ? '已禁用' : '正常' }}</span></td>
            <td class="hide-sm">
              <span v-if="preferenceTags(row).length" class="pref-cell"><span v-for="p in preferenceTags(row)" :key="p" class="mini-tag">{{ p }}</span></span>
              <span v-else class="text-muted">-</span>
            </td>
            <td class="hide-sm cell-time">{{ formatTime(row.createdAt) }}</td>
            <td class="hide-sm cell-time">{{ formatTime(row.updatedAt) }}</td>
            <td>
              <div class="action-btns">
                <button class="action-btn" @click="openDetail(row)">详情</button>
                <button class="action-btn edit" v-if="row.memberLevel !== 1" @click="upgradeMember(row)">升级会员</button>
                <button class="action-btn" :class="isDisabled(row) ? 'restore' : 'danger'" v-if="row.role !== 'ADMIN'" @click="toggleStatus(row)">{{ isDisabled(row) ? '启用' : '禁用' }}</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && users.length === 0"><td colspan="13" class="empty-row">暂无用户数据</td></tr>
        </tbody>
      </table>
    </div>
    <div class="pagination" v-if="total > pageSize">
      <button :disabled="pageNum <= 1" @click="pageNum--; fetchUsers()">上一页</button>
      <span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span>
      <button :disabled="pageNum >= totalPages" @click="pageNum++; fetchUsers()">下一页</button>
    </div>

    <div v-if="detailTarget" class="modal-mask" @click.self="detailTarget = null">
      <div class="modal-content modal-lg"><div class="modal-header"><h3>用户详情 #{{ detailTarget.id }}</h3><button class="modal-close" @click="detailTarget = null">&times;</button></div>
        <div class="modal-body dialog-body">
          <div class="detail-hero">
            <img v-if="getAvatar(detailTarget)" :src="getAvatar(detailTarget)" class="detail-avatar" />
            <span v-else class="detail-avatar-placeholder">{{ (detailTarget.username || '?').charAt(0).toUpperCase() }}</span>
            <div class="detail-hero-info">
              <div class="detail-name">{{ detailTarget.username }}</div>
              <div class="detail-meta">
                <span class="tag" :class="detailTarget.role === 'ADMIN' ? 'tag-danger' : 'tag-default'">{{ detailTarget.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
                <span class="tag" :class="detailTarget.memberLevel === 1 ? 'tag-warning' : 'tag-default'">{{ detailTarget.memberLevel === 1 ? 'VIP 会员' : '免费用户' }}</span>
                <span class="tag" :class="isDisabled(detailTarget) ? 'tag-danger' : 'tag-success'">{{ isDisabled(detailTarget) ? '已禁用' : '正常' }}</span>
                <span class="meta-item" v-if="detailTarget.memberPoints != null">积分 {{ detailTarget.memberPoints }}</span>
              </div>
            </div>
          </div>
          <div class="kv-grid">
            <div class="kv-item"><span class="kv-label">邮箱</span><span class="kv-value">{{ detailTarget.email || '-' }}</span></div>
            <div class="kv-item"><span class="kv-label">手机号</span><span class="kv-value">{{ detailTarget.phone || '-' }}</span></div>
            <div class="kv-item"><span class="kv-label">注册时间</span><span class="kv-value">{{ formatTime(detailTarget.createdAt) }}</span></div>
            <div class="kv-item"><span class="kv-label">最近更新</span><span class="kv-value">{{ formatTime(detailTarget.updatedAt) }}</span></div>
            <div class="kv-item"><span class="kv-label">会员积分</span><span class="kv-value">{{ detailTarget.memberPoints ?? 0 }}</span></div>
            <div class="kv-item"><span class="kv-label">会员等级ID</span><span class="kv-value">{{ detailTarget.memberLevelId ?? '-' }}</span></div>
            <div class="kv-item"><span class="kv-label">账号状态</span><span class="kv-value">{{ isDisabled(detailTarget) ? '已禁用' : '正常' }}</span></div>
            <div class="kv-item"><span class="kv-label">AI 内容保留天数</span><span class="kv-value">{{ detailTarget.aiRetentionDays ?? '-' }}</span></div>
            <div class="kv-item"><span class="kv-label">创意风向标</span><span class="kv-value">{{ detailTarget.personalizationEnabled ? '已开启' : '未开启' }}</span></div>
          </div>
          <div class="detail-block" v-if="preferenceTags(detailTarget).length">
            <h4>偏好设置</h4>
            <div><span v-for="p in preferenceTags(detailTarget)" :key="p" class="mini-tag">{{ p }}</span></div>
          </div>
          <div class="detail-block" v-if="detailTarget.preferences">
            <h4>偏好原始数据</h4>
            <p class="detail-text mono">{{ preferencesRaw(detailTarget) }}</p>
          </div>
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="detailTarget = null">关闭</button></div>
      </div>
    </div>

    <div v-if="upgradeTarget" class="modal-mask" @click.self="upgradeTarget = null">
      <div class="modal-content modal-sm"><div class="modal-header"><h3>升级会员</h3><button class="modal-close" @click="upgradeTarget = null">&times;</button></div><div class="modal-body"><p class="audit-hint">确定将「{{ upgradeTarget.username }}」升级为 VIP 会员吗？</p></div><div class="modal-footer"><button class="btn-cancel" @click="upgradeTarget = null">取消</button><button class="btn-submit" @click="doUpgrade" :disabled="upgrading">{{ upgrading ? '处理中...' : '确认升级' }}</button></div></div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@tourist/api/request'
const users = ref([]); const total = ref(0); const pageNum = ref(1); const pageSize = 20; const loading = ref(false); const keyword = ref(''); const detailTarget = ref(null); const upgradeTarget = ref(null); const upgrading = ref(false)
const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
function assetUrl(url) { if (!url || typeof url !== 'string' || !url.startsWith('/')) return url; if (!/^\/(avatars|uploads|images|icons|foods|cultures)\//.test(url)) return url; if (url.startsWith(import.meta.env.BASE_URL)) return url; return import.meta.env.BASE_URL.replace(/\/$/, '') + url }
function getAvatar(row) { if (!row?.avatar) return null; return row.avatar.startsWith('http') ? row.avatar : assetUrl(row.avatar) }
function preferenceTags(row) {
  if (!row?.preferences) return []
  if (Array.isArray(row.preferences)) return row.preferences
  try { const v = JSON.parse(row.preferences); return Array.isArray(v) ? v : [] } catch { return [] }
}
function preferencesRaw(row) { if (!row?.preferences) return ''; if (typeof row.preferences === 'string') return row.preferences; try { return JSON.stringify(row.preferences, null, 2) } catch { return String(row.preferences) } }
function formatTime(str) { if (!str) return '-'; return String(str).replace('T', ' ').replace(/\.\d+$/, '').substring(0, 16) }
const search = () => { pageNum.value = 1; fetchUsers() }
const resetFilter = () => { keyword.value = ''; pageNum.value = 1; fetchUsers() }
async function fetchUsers() {
  loading.value = true
  try {
    const res = await request.get('/admin/users', { params: { pageNum: pageNum.value, pageSize, keyword: keyword.value || undefined } })
    users.value = res.data?.rows || []; total.value = res.data?.total || 0
  } catch {} finally { loading.value = false }
}
function openDetail(row) { detailTarget.value = row }
function upgradeMember(row) { upgradeTarget.value = row }
function isDisabled(row) { return row?.status === 0 }
async function toggleStatus(row) {
  const next = isDisabled(row) ? 1 : 0
  const action = next === 0 ? '禁用' : '启用'
  if (!confirm(`确定${action}用户「${row.username}」吗？${next === 0 ? '禁用后该账号将无法登录。' : ''}`)) return
  try {
    await request.put(`/admin/users/${row.id}/status`, { status: next })
    fetchUsers()
  } catch (e) { alert(e?.response?.data?.message || e?.message || `${action}失败，请稍后重试`) }
}
async function doUpgrade() {
  if (!upgradeTarget.value) return
  upgrading.value = true
  try {
    await request.put(`/admin/users/${upgradeTarget.value.id}/member`)
    upgradeTarget.value = null
    fetchUsers()
  } catch (e) { alert(e?.response?.data?.message || e?.message || '升级失败，请稍后重试') }
  finally { upgrading.value = false }
}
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
.btn-reset { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; color: #6B6560; cursor: pointer; }
.btn-reset:hover { border-color: var(--primary); color: var(--primary); }
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 1100px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; white-space: nowrap; }
.data-table td { padding: 12px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; }
.cell-time { color: #8A8580; font-size: 13px; white-space: nowrap; }
.user-name { font-weight: 600; }
.avatar-img { width: 40px; height: 40px; border-radius: 50%; object-fit: cover; }
.avatar-placeholder { display: inline-flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 50%; background: linear-gradient(135deg, #C8553D, #F28F3B); color: #fff; font-weight: 700; font-size: 16px; }
.text-muted { color: #A8A29E; }
.mini-tag { display: inline-block; padding: 2px 8px; border-radius: 100px; font-size: 11px; font-weight: 500; color: #6B6560; background: rgba(107,101,96,.08); border: 1px solid rgba(107,101,96,.14); white-space: nowrap; }
.pref-cell { display: flex; flex-wrap: wrap; gap: 4px; }
.points-badge { display: inline-flex; align-items: center; font-size: 13px; font-weight: 700; color: #B8860B; background: rgba(184,134,11,.08); padding: 3px 10px; border-radius: 6px; }
.tag { display: inline-block; font-family: var(--font-body); font-size: 12px; font-weight: 600; padding: 3px 12px; border-radius: 100px; border: 1px solid; }
.tag-default { color: #6B6560; background: rgba(107,101,96,0.06); border-color: rgba(107,101,96,0.12); }
.tag-danger { color: #C8553D; background: rgba(200,85,61,0.06); border-color: rgba(200,85,61,0.15); }
.tag-warning { color: #B8860B; background: rgba(184,134,11,0.06); border-color: rgba(184,134,11,0.15); }
.tag-success { color: #4A7C59; background: rgba(74,124,89,0.08); border-color: rgba(74,124,89,0.20); }
.empty-row { text-align: center; padding: 48px; color: #8A8580; }
.action-btns { display: flex; gap: 6px; }
.action-btn { padding: 5px 10px; border-radius: 6px; font-family: var(--font-body); font-size: 12px; border: 1px solid rgba(0,0,0,0.08); background: #fff; cursor: pointer; transition: all 0.2s; }
.action-btn:hover { border-color: var(--primary); color: var(--primary); }
.action-btn.edit { color: #B8860B; border-color: rgba(184,134,11,0.25); }
.action-btn.edit:hover { background: rgba(184,134,11,0.10); border-color: #B8860B; color: #B8860B; }
.action-btn.danger { color: #C8553D; border-color: rgba(200,85,61,0.25); }
.action-btn.danger:hover { background: rgba(200,85,61,0.10); border-color: #C8553D; color: #C8553D; }
.action-btn.restore { color: #4A7C59; border-color: rgba(74,124,89,0.28); }
.action-btn.restore:hover { background: rgba(74,124,89,0.10); border-color: #4A7C59; color: #4A7C59; }
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; }
.pagination button { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.pagination button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.pagination button:disabled { opacity: 0.4; cursor: not-allowed; }
.page-info { font-family: var(--font-body); font-size: 14px; color: #8A8580; }
.modal-mask { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: #fff; border-radius: 16px; width: 520px; max-width: 95vw; max-height: 90vh; overflow-y: auto; box-shadow: 0 24px 80px rgba(26,22,20,0.18); }
.modal-sm { width: 400px; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 22px 24px 0; }
.modal-header h3 { font-family: var(--font-display); font-size: 20px; color: #1A1614; margin: 0; }
.modal-close { width: 32px; height: 32px; border: none; background: none; font-size: 22px; color: #8A8580; cursor: pointer; }
.modal-body { padding: 20px 24px; }
.dialog-body { max-height: 60vh; overflow-y: auto; }
.modal-footer { display: flex; justify-content: flex-end; gap: 12px; padding: 0 24px 22px; }
.detail-hero { display: flex; gap: 16px; align-items: center; margin-bottom: 18px; }
.detail-avatar { width: 64px; height: 64px; border-radius: 50%; object-fit: cover; flex-shrink: 0; }
.detail-avatar-placeholder { display: inline-flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 50%; background: linear-gradient(135deg, #C8553D, #F28F3B); color: #fff; font-weight: 700; font-size: 24px; flex-shrink: 0; }
.detail-name { font-family: var(--font-display); font-size: 22px; color: #1A1614; margin-bottom: 8px; }
.detail-meta { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; font-family: var(--font-body); font-size: 13px; color: #6B6560; }
.meta-item { display: inline-flex; align-items: center; gap: 3px; }
.kv-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin-bottom: 16px; }
.kv-item { display: flex; flex-direction: column; gap: 4px; background: #FAF9F7; border: 1px solid rgba(0,0,0,0.04); border-radius: 10px; padding: 10px 14px; }
.kv-label { font-size: 12px; color: #8A8580; }
.kv-value { font-family: var(--font-body); font-size: 14px; color: #1A1614; word-break: break-all; }
.detail-block { margin-bottom: 18px; }
.detail-block h4 { font-family: var(--font-body); font-size: 13px; font-weight: 700; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; margin: 0 0 8px; }
.detail-text { font-family: var(--font-body); font-size: 14px; line-height: 1.8; color: #4A4540; margin: 0; white-space: pre-wrap; background: #FAF9F7; border: 1px solid rgba(0,0,0,0.04); border-radius: 10px; padding: 12px 14px; }
.detail-text.mono { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; }
.btn-cancel { padding: 10px 22px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }
.audit-hint { font-family: var(--font-body); font-size: 14px; color: #4A4540; margin-bottom: 12px; }
.hide-sm { display: table-cell; }
@media (max-width: 768px) { .page-title { font-size: 24px; } .modal-content { width: 95vw; } .hide-sm { display: none; } .kv-grid { grid-template-columns: 1fr; } }
</style>