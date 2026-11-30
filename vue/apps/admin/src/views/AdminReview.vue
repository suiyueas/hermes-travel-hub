<template>
  <div class="admin-review">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">评价管理</h2>
        <span class="page-subtitle">审核与管理用户评价</span>
      </div>
      <div class="header-right">
        <button class="btn-export" @click="handleExport">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
          导出 CSV
        </button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-grid">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <div class="stat-accent" :style="{ background: s.accent }" />
        <div class="stat-icon" :style="{ background: s.bg, color: s.accent }">
          <span v-html="s.icon" />
        </div>
        <div class="stat-info">
          <span class="stat-num">{{ s.value }}</span>
          <span class="stat-label">{{ s.label }}</span>
        </div>
      </div>
    </div>

    <!-- 搜索筛选栏 -->
    <div class="filter-bar">
      <div class="search-box">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="searchKeyword" placeholder="搜索评价内容或用户名..." @keyup.enter="search" />
      </div>
      <select v-model="filterStatus" @change="search" class="filter-select">
        <option :value="null">全部状态</option>
        <option :value="0">待审核</option>
        <option :value="1">已通过</option>
        <option :value="2">已驳回</option>
      </select>
      <button class="btn-search" @click="search">搜索</button>
    </div>

    <!-- 评价表格 -->
    <div class="table-wrapper">
      <table class="data-table">
        <thead>
          <tr>
            <th style="width: 50px">ID</th>
            <th style="width: 160px">用户</th>
            <th style="width: 80px">评分</th>
            <th>内容</th>
            <th style="width: 90px">状态</th>
            <th style="width: 80px">点赞/回复</th>
            <th style="width: 100px">时间</th>
            <th style="width: 180px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in reviews" :key="r.id">
            <td class="cell-id">#{{ r.id }}</td>
            <td>
              <div class="user-cell">
                <div class="user-avatar">{{ r.username?.charAt(0) || '用' }}</div>
                <span class="user-name">{{ r.username || '匿名' }}</span>
              </div>
            </td>
            <td>
              <div class="stars-cell">
                <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= r.rating }">★</span>
              </div>
            </td>
            <td>
              <div class="content-cell">
                <div v-if="r.title" class="review-title-sm">{{ r.title }}</div>
                <div class="review-text">{{ r.content }}</div>
                <div v-if="r.images" class="review-imgs">
                  <img v-for="(img, idx) in parseImages(r.images)" :key="idx" :src="assetUrl(img)" class="thumb" @error="onImgError" />
                </div>
              </div>
            </td>
            <td>
              <span class="status-tag" :class="statusClass(r.isApproved)">
                {{ statusText(r.isApproved) }}
              </span>
              <div v-if="r.rejectReason" class="reject-reason" :title="r.rejectReason">驳回: {{ r.rejectReason }}</div>
            </td>
            <td class="cell-center">
              <span class="like-count">👍 {{ r.likes || 0 }}</span>
              <span class="reply-count">💬 {{ r.replyCount || 0 }}</span>
            </td>
            <td class="cell-time">{{ formatDate(r.createdAt) }}</td>
            <td>
              <div class="action-btns">
                <button v-if="r.isApproved === 0" class="action-btn approve" @click="openAudit(r, 1)">通过</button>
                <button v-if="r.isApproved === 0" class="action-btn reject" @click="openAudit(r, 2)">驳回</button>
                <button class="action-btn reply" @click="openReply(r)">回复</button>
                <button class="action-btn del" @click="confirmDelete(r)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && reviews.length === 0">
            <td colspan="8" class="empty-row">暂无评价数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="total > pageSize">
      <button :disabled="pageNum <= 1" @click="pageNum--; loadData()">上一页</button>
      <span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span>
      <button :disabled="pageNum >= totalPages" @click="pageNum++; loadData()">下一页</button>
    </div>

    <!-- 举报处理队列 -->
    <div class="report-section">
      <div class="report-head">
        <h3 class="report-title">🚩 举报处理队列</h3>
        <div class="report-tools">
          <select v-model="reportStatus" @change="loadReports" class="filter-select">
            <option :value="0">待处理</option>
            <option :value="1">已处理</option>
            <option :value="2">已驳回</option>
          </select>
          <button class="btn-search" @click="loadReports">刷新</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr><th style="width:60px">ID</th><th style="width:90px">评价</th><th>举报理由</th><th style="width:120px">举报人</th><th style="width:110px">时间</th><th style="width:160px">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="rep in reports" :key="rep.id">
            <td class="cell-id">#{{ rep.id }}</td>
            <td>#{{ rep.review_id }} · ★{{ rep.review_rating || 0 }}</td>
            <td><div class="review-text">{{ rep.reason }}</div><div class="review-text muted">{{ String(rep.review_content || '').slice(0, 60) }}</div></td>
            <td>{{ rep.reporter_name || '匿名' }}</td>
            <td class="cell-time">{{ formatDate(rep.created_at) }}</td>
            <td>
              <div class="action-btns" v-if="rep.status === 0">
                <button class="action-btn approve" @click="handleReportAction(rep, 1)">标记已处理</button>
                <button class="action-btn reject" @click="handleReportAction(rep, 2)">驳回</button>
              </div>
              <span v-else class="status-tag" :class="rep.status === 1 ? 'pass' : 'reject'">{{ rep.status === 1 ? '已处理' : '已驳回' }}</span>
            </td>
          </tr>
          <tr v-if="!reports.length"><td colspan="6" class="empty-row">当前队列暂无记录</td></tr>
        </tbody>
      </table>
    </div>

    <!-- 审核弹窗 -->
    <div v-if="auditDialog.visible" class="modal-mask" @click.self="auditDialog.visible = false">
      <div class="modal-content">
        <div class="modal-header">
          <h3>{{ auditDialog.action === 1 ? '审核通过' : '驳回评价' }}</h3>
          <button class="modal-close" @click="auditDialog.visible = false">&times;</button>
        </div>
        <div class="modal-body">
          <p v-if="auditDialog.action === 2" class="audit-hint">请输入驳回理由：</p>
          <textarea v-if="auditDialog.action === 2" v-model="auditDialog.reason" rows="3" placeholder="说明驳回原因..." class="form-textarea"></textarea>
          <p v-else class="audit-hint">确认通过该评价？通过后将计算入景点评分。</p>
        </div>
        <div class="modal-footer">
          <button class="btn-cancel" @click="auditDialog.visible = false">取消</button>
          <button class="btn-submit" @click="doAudit">确认</button>
        </div>
      </div>
    </div>

    <!-- 回复弹窗 -->
    <div v-if="replyDialog.visible" class="modal-mask" @click.self="replyDialog.visible = false">
      <div class="modal-content">
        <div class="modal-header">
          <h3>管理员回复</h3>
          <button class="modal-close" @click="replyDialog.visible = false">&times;</button>
        </div>
        <div class="modal-body">
          <div class="reply-context">
            <span class="ctx-label">评价内容：</span>
            <span class="ctx-text">{{ replyDialog.review?.content?.substring(0, 100) }}{{ replyDialog.review?.content?.length > 100 ? '...' : '' }}</span>
          </div>
          <textarea v-model="replyDialog.content" rows="3" placeholder="输入回复内容..." class="form-textarea"></textarea>
        </div>
        <div class="modal-footer">
          <button class="btn-cancel" @click="replyDialog.visible = false">取消</button>
          <button class="btn-submit" @click="doReply" :disabled="!replyDialog.content.trim()">发送回复</button>
        </div>
      </div>
    </div>

    <!-- 删除确认弹窗 -->
    <div v-if="deleteDialog.visible" class="modal-mask" @click.self="deleteDialog.visible = false">
      <div class="modal-content modal-sm">
        <div class="modal-header">
          <h3>确认删除</h3>
          <button class="modal-close" @click="deleteDialog.visible = false">&times;</button>
        </div>
        <div class="modal-body">
          <p class="audit-hint">确认软删除该评价？删除后用户端将不再显示。</p>
        </div>
        <div class="modal-footer">
          <button class="btn-cancel" @click="deleteDialog.visible = false">取消</button>
          <button class="btn-submit danger" @click="doDelete">确认删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import { getAdminReviews, getReviewStats, auditReview, adminReply, adminDeleteReview, exportReviews } from '@tourist/api/adminReview'
import { getReportQueue, handleReport } from '@tourist/api/review'
import { ElMessage, ElMessageBox } from 'element-plus'

const reviews = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const searchKeyword = ref('')
const filterStatus = ref(null)

const stats = ref({ totalCount: 0, todayCount: 0, pendingCount: 0, avgRating: 0, imageRate: 0 })

const statCards = computed(() => [
  { label: '评价总数', value: stats.value.totalCount || 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>', bg: 'rgba(200,85,61,0.08)', accent: '#C8553D' },
  { label: '今日新增', value: stats.value.todayCount || 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>', bg: 'rgba(42,157,143,0.08)', accent: '#2A9D8F' },
  { label: '待审核', value: stats.value.pendingCount || 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>', bg: 'rgba(242,143,59,0.08)', accent: '#F28F3B' },
  { label: '平均评分', value: stats.value.avgRating ? Number(stats.value.avgRating).toFixed(1) : '0.0', icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>', bg: 'rgba(123,104,238,0.08)', accent: '#7B68EE' },
  { label: '有图率', value: (stats.value.imageRate || 0) + '%', icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/></svg>', bg: 'rgba(42,157,143,0.08)', accent: '#2A9D8F' }
])

const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)

const auditDialog = reactive({ visible: false, review: null, action: 1, reason: '' })
const replyDialog = reactive({ visible: false, review: null, content: '' })
const deleteDialog = reactive({ visible: false, review: null })

const reports = ref([])
const reportStatus = ref(0)

const loadReports = async () => {
  try {
    const res = await getReportQueue(reportStatus.value)
    reports.value = res.data || []
  } catch (e) { console.error('加载举报队列失败', e) }
}

const handleReportAction = async (report, status) => {
  try {
    const { value } = await ElMessageBox.prompt(status === 1 ? '处理说明（可选）' : '驳回理由（可选）', '处理举报', {
      confirmButtonText: '确认', cancelButtonText: '取消', inputPlaceholder: '填写处理说明'
    })
    await handleReport(report.id, { status, handleNote: value || '' })
    ElMessage.success('已处理')
    loadReports()
  } catch (e) { /* 取消或失败 */ }
}

const statusClass = (s) => s === 1 ? 'pass' : s === 2 ? 'reject' : 'pending'
const statusText = (s) => s === 1 ? '已通过' : s === 2 ? '已驳回' : '待审核'

const parseImages = (images) => {
  if (!images) return []
  try { return JSON.parse(images) } catch { return images.split(',').filter(Boolean) }
}

// 管理端 base 为 /admin/，数据里的 /images、/cultures 等静态路径需要补前缀
const assetUrl = (url) => {
  if (!url || typeof url !== 'string' || !url.startsWith('/')) return url
  if (!/^\/(images|cultures|foods|icons)\//.test(url)) return url
  if (url.startsWith(import.meta.env.BASE_URL)) return url
  return import.meta.env.BASE_URL.replace(/\/$/, '') + url
}

// 历史假数据（如 example.com）加载失败时直接隐藏，避免出现破图占位
const onImgError = (e) => { e.target.style.display = 'none' }

const formatDate = (d) => {
  if (!d) return ''
  const dt = new Date(d)
  return dt.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' }) + ' ' + dt.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const search = () => { pageNum.value = 1; loadData() }

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAdminReviews({
      keyword: searchKeyword.value || undefined,
      status: filterStatus.value,
      pageNum: pageNum.value,
      pageSize
    })
    if (res.code === 200) {
      reviews.value = res.data?.rows || []
      total.value = res.data?.total || 0
    }
  } catch (e) { console.error('加载评价失败', e) }
  finally { loading.value = false }
}

const loadStats = async () => {
  try {
    const res = await getReviewStats()
    if (res.code === 200 && res.data) stats.value = res.data
  } catch (e) { /* ignore */ }
}

const openAudit = (review, action) => {
  auditDialog.review = review
  auditDialog.action = action
  auditDialog.reason = ''
  auditDialog.visible = true
}

const doAudit = async () => {
  if (auditDialog.action === 2 && !auditDialog.reason.trim()) {
    ElMessage.warning('请输入驳回理由')
    return
  }
  try {
    await auditReview(auditDialog.review.id, {
      status: auditDialog.action,
      rejectReason: auditDialog.action === 2 ? auditDialog.reason : undefined
    })
    ElMessage.success(auditDialog.action === 1 ? '审核通过' : '已驳回')
    auditDialog.visible = false
    loadData()
    loadStats()
  } catch (e) { ElMessage.error('操作失败') }
}

const openReply = (review) => {
  replyDialog.review = review
  replyDialog.content = ''
  replyDialog.visible = true
}

const doReply = async () => {
  if (!replyDialog.content.trim()) return
  try {
    await adminReply(replyDialog.review.id, { content: replyDialog.content })
    ElMessage.success('回复成功')
    replyDialog.visible = false
    loadData()
  } catch (e) { ElMessage.error('回复失败') }
}

const confirmDelete = (review) => {
  deleteDialog.review = review
  deleteDialog.visible = true
}

const doDelete = async () => {
  try {
    await adminDeleteReview(deleteDialog.review.id)
    ElMessage.success('已删除')
    deleteDialog.visible = false
    loadData()
    loadStats()
  } catch (e) { ElMessage.error('删除失败') }
}

const handleExport = async () => {
  try {
    const res = await exportReviews({
      keyword: searchKeyword.value || undefined,
      status: filterStatus.value
    })
    if (res.code === 200 && res.data) {
      const blob = new Blob(['\uFEFF' + res.data], { type: 'text/csv;charset=utf-8;' })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = '评价导出_' + new Date().toISOString().slice(0, 10) + '.csv'
      a.click()
      URL.revokeObjectURL(url)
      ElMessage.success('导出成功')
    }
  } catch (e) { ElMessage.error('导出失败') }
}

onMounted(() => {
  loadData()
  loadStats()
  loadReports()
})
</script>

<style scoped>
.report-section { margin-top: 28px; padding: 20px; background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 14px; }
.report-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.report-title { margin: 0; font-size: 18px; color: #1A1614; }
.report-tools { display: flex; gap: 8px; }
.review-text.muted { color: #9A9590; font-size: 12px; margin-top: 4px; }
@keyframes revealUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.admin-review {
  --primary: #C8553D;
  --accent: #F28F3B;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  padding-bottom: 32px;
}

/* 页面头部 */
.page-header {
  display: flex; justify-content: space-between; align-items: flex-start;
  margin-bottom: 28px;
  animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}
.page-title {
  font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px;
  position: relative; display: inline-block;
}
.page-title::after {
  content: ''; position: absolute; bottom: -4px; left: 0;
  width: 48px; height: 3px; border-radius: 2px;
  background: linear-gradient(90deg, var(--primary), var(--accent));
}
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }
.btn-export {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 10px 20px; border-radius: 10px; border: 1.5px solid rgba(0,0,0,0.12);
  background: #fff; color: #1A1614;
  font-family: var(--font-body); font-size: 14px; cursor: pointer;
  transition: all 0.25s;
}
.btn-export:hover { border-color: var(--primary); color: var(--primary); background: rgba(200,85,61,0.04); }

/* 统计卡片 */
.stat-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 16px; margin-bottom: 28px; }
.stat-card {
  background: #fff; border-radius: 14px; padding: 20px;
  display: flex; align-items: center; gap: 14px;
  border: 1px solid rgba(0,0,0,0.04); position: relative; overflow: hidden;
  animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}
.stat-accent { position: absolute; left: 0; top: 0; bottom: 0; width: 4px; border-radius: 0 4px 4px 0; opacity: 0.7; }
.stat-icon { width: 46px; height: 46px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-num { display: block; font-family: var(--font-display); font-size: 26px; color: #1A1614; line-height: 1; }
.stat-label { font-family: var(--font-body); font-size: 13px; color: #8A8580; }

/* 筛选栏 */
.filter-bar {
  display: flex; gap: 12px; margin-bottom: 20px;
  animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.1s both;
}
.search-box {
  display: flex; align-items: center; gap: 8px; flex: 1;
  background: #fff; border: 1px solid rgba(0,0,0,0.08); border-radius: 10px; padding: 10px 14px;
}
.search-box:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.search-box svg { color: #8A8580; flex-shrink: 0; }
.search-box input { flex: 1; border: none; outline: none; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: transparent; }
.filter-select {
  padding: 10px 14px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08);
  background: #fff; font-family: var(--font-body); font-size: 14px; color: #1A1614; outline: none; cursor: pointer;
}
.btn-search {
  padding: 10px 22px; border-radius: 10px; border: none;
  background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer;
  transition: background 0.2s;
}
.btn-search:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }

/* 表格 */
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 900px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; }
.data-table td { padding: 14px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; }
.cell-center { text-align: center; }
.empty-row { text-align: center; padding: 48px; color: #8A8580; }

.user-cell { display: flex; align-items: center; gap: 10px; }
.user-avatar { width: 34px; height: 34px; border-radius: 50%; background: linear-gradient(135deg, #E8DDD4, #D4C8BC); color: #1A1614; font-family: var(--font-display); font-size: 14px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.user-name { font-weight: 500; }

.stars-cell { display: flex; gap: 1px; }
.star { color: #ddd; font-size: 14px; }
.star.filled { color: #F28F3B; }

.content-cell { max-width: 280px; }
.review-title-sm { font-weight: 600; margin-bottom: 4px; color: #1A1614; }
.review-text { color: #4A4540; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.review-imgs { display: flex; gap: 4px; margin-top: 6px; }
.thumb { width: 40px; height: 40px; object-fit: cover; border-radius: 6px; }

.status-tag { display: inline-block; padding: 4px 10px; border-radius: 6px; font-size: 12px; font-weight: 600; }
.status-tag.pending { background: rgba(242,143,59,0.1); color: #F28F3B; }
.status-tag.pass { background: rgba(42,157,143,0.1); color: #2A9D8F; }
.status-tag.reject { background: rgba(230,57,70,0.1); color: #E63946; }
.reject-reason { font-size: 11px; color: #E63946; margin-top: 2px; max-width: 80px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.like-count { margin-right: 8px; color: #666; font-size: 13px; }
.reply-count { color: #666; font-size: 13px; }
.cell-time { color: #8A8580; font-size: 13px; white-space: nowrap; }

.action-btns { display: flex; gap: 6px; flex-wrap: wrap; }
.action-btn {
  padding: 5px 10px; border-radius: 6px; font-family: var(--font-body); font-size: 12px;
  border: 1px solid rgba(0,0,0,0.08); background: #fff; cursor: pointer;
  transition: all 0.2s;
}
.action-btn.approve:hover { background: #2A9D8F; border-color: #2A9D8F; color: #fff; }
.action-btn.reject:hover { background: #E63946; border-color: #E63946; color: #fff; }
.action-btn.reply:hover { background: #7B68EE; border-color: #7B68EE; color: #fff; }
.action-btn.del:hover { background: #E63946; border-color: #E63946; color: #fff; }

/* 分页 */
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; }
.pagination button { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; transition: all 0.2s; }
.pagination button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.pagination button:disabled { opacity: 0.4; cursor: not-allowed; }
.page-info { font-family: var(--font-body); font-size: 14px; color: #8A8580; }

/* 弹窗 */
.modal-mask { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: #fff; border-radius: 16px; width: 480px; max-width: 90vw; box-shadow: 0 24px 80px rgba(26,22,20,0.18); overflow: hidden; }
.modal-sm { width: 400px; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 22px 24px 0; }
.modal-header h3 { font-family: var(--font-display); font-size: 20px; color: #1A1614; margin: 0; }
.modal-close { width: 32px; height: 32px; border: none; background: none; font-size: 22px; color: #8A8580; cursor: pointer; }
.modal-body { padding: 20px 24px; }
.modal-footer { display: flex; justify-content: flex-end; gap: 12px; padding: 0 24px 22px; }
.audit-hint { font-family: var(--font-body); font-size: 14px; color: #4A4540; margin-bottom: 12px; }
.form-textarea { width: 100%; padding: 10px 14px; border: 1px solid rgba(0,0,0,0.12); border-radius: 10px; font-family: var(--font-body); font-size: 14px; resize: vertical; outline: none; box-sizing: border-box; }
.form-textarea:focus { border-color: var(--primary); }
.reply-context { display: flex; gap: 8px; margin-bottom: 12px; padding: 10px; background: #F8F7F5; border-radius: 8px; font-size: 13px; }
.ctx-label { color: #8A8580; flex-shrink: 0; }
.ctx-text { color: #4A4540; }
.btn-cancel { padding: 10px 22px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }
.btn-submit.danger { background: #E63946; }
.btn-submit.danger:hover { background: #c62828; }

@media (max-width: 1200px) { .stat-grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 768px) {
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
  .filter-bar { flex-wrap: wrap; }
  .page-title { font-size: 24px; }
  .stat-num { font-size: 22px; }
}
</style>
