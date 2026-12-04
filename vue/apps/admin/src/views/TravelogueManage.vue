<template>
  <div class="travelogue-manage">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-header-left">
        <h2 class="page-title">游记审核</h2>
        <span class="page-subtitle">审核管理与内容质量控制</span>
      </div>
      <div class="page-header-right">
        <button class="btn-batch" :disabled="selectedIds.length === 0" @click="handleBatch('approve')">
          批量通过 ({{ selectedIds.length }})
        </button>
        <button class="btn-batch-reject" :disabled="selectedIds.length === 0" @click="handleBatch('reject')">
          批量驳回
        </button>
      </div>
    </div>

    <!-- 1. 审核统计看板 -->
    <div class="stats-bar">
      <div
        v-for="s in statCards"
        :key="s.key"
        class="stat-card"
        :class="{ active: filterStatus === s.filter }"
        @click="toggleStatusFilter(s.filter)"
      >
        <span class="stat-num">{{ stats[s.key] || 0 }}</span>
        <span class="stat-label">{{ s.label }}</span>
        <div class="stat-accent" :style="{ background: s.color }" />
      </div>
    </div>

    <!-- 2. 筛选栏 -->
    <div class="filter-bar">
      <div class="filter-left">
        <input
          v-model="filterKeyword"
          class="filter-input"
          placeholder="搜索标题 / 作者..."
          @keyup.enter="fetchData(1)"
        />
        <select v-model="filterTag" class="filter-select" @change="fetchData(1)">
          <option value="">全部标签</option>
          <option v-for="t in tagOptions" :key="t" :value="t">{{ t }}</option>
        </select>
        <input v-model="filterStartDate" type="date" class="filter-input" @change="fetchData(1)" />
        <input v-model="filterEndDate" type="date" class="filter-input" @change="fetchData(1)" />
      </div>
      <div class="filter-right">
        <button class="btn-reset" @click="resetFilters">重置</button>
      </div>
    </div>

    <!-- 3. 卡片式列表 -->
    <div class="card-list" v-loading="loading">
      <div
        v-for="item in travelogues"
        :key="item.id"
        class="card-item"
        :class="{ selected: selectedIds.includes(item.id) }"
      >
        <!-- 复选框 -->
        <input
          type="checkbox"
          class="card-checkbox"
          :checked="selectedIds.includes(item.id)"
          @change="toggleSelect(item.id)"
        />

        <!-- 缩略图 -->
        <div class="card-thumb" @click="openPanel(item)">
          <img v-if="item.images?.length" :src="item.images[0]" :alt="item.title" />
          <div v-else class="thumb-placeholder">无图</div>
          <span v-if="item.isAiGenerated" class="ai-badge">AI</span>
        </div>

        <!-- 内容区域 -->
        <div class="card-body" @click="openPanel(item)">
          <div class="card-title-row">
            <span class="card-title">{{ item.title }}</span>
            <span class="card-status" :class="statusClass(item.status)">{{ statusLabel(item.status) }}</span>
          </div>
          <div class="card-meta">
            <span class="card-author">{{ item.authorName || item.username || `用户#${item.userId}` }}</span>
            <span class="card-dot">·</span>
            <span class="card-date">{{ formatDate(item.createdAt) }}</span>
          </div>
          <div class="card-tags" v-if="parseTags(item.tags).length">
            <span v-for="tag in parseTags(item.tags).slice(0, 3)" :key="tag" class="tag-chip">{{ tag }}</span>
          </div>
          <div class="card-warnings">
            <span v-if="item._audit?.hasSensitiveWords" class="warn-badge warn-danger">敏感词</span>
            <span v-if="item._audit?.hasHighSimilarity" class="warn-badge warn-warn">相似度{{ item._audit.maxSimilarity }}%</span>
            <span v-if="item._audit?.hasInvalidSpots" class="warn-badge warn-info">景点失效</span>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="card-actions">
          <button class="btn-action btn-approve" @click.stop="handleAudit(item.id, 'approve')">通过</button>
          <button class="btn-action btn-reject" @click.stop="handleAudit(item.id, 'reject')">驳回</button>
          <button class="btn-action btn-pending" @click.stop="handleAudit(item.id, 'pending')">待定</button>
          <button class="btn-action btn-delete" @click.stop="handleDelete(item)">删除</button>
        </div>
      </div>

      <div v-if="!loading && travelogues.length === 0" class="empty-state">暂无游记数据</div>
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="pageNum"
        :total="total"
        :page-size="pageSize"
        layout="total, prev, pager, next"
        @current-change="fetchData"
      />
    </div>

    <!-- 4. 侧边详情面板 -->
    <el-drawer
      v-model="panelVisible"
      :title="panelData?.title || '游记详情'"
      direction="rtl"
      size="520px"
      :before-close="closePanel"
    >
      <div v-if="panelData" class="panel-content">
        <!-- 游记预览 -->
        <div class="panel-preview">
          <div class="panel-cover" v-if="panelData.images?.length">
            <img :src="assetUrl(panelData.images[0])" :alt="panelData.title" />
          </div>
          <h3 class="panel-title">{{ panelData.title }}</h3>
          <div class="panel-meta">
            <span>{{ panelData.authorName || panelData.username || `用户#${panelData.userId}` }}</span>
            <span>·</span>
            <span>{{ formatDate(panelData.createdAt) }}</span>
            <span v-if="panelData.isAiGenerated" class="ai-badge">AI生成</span>
          </div>
          <div class="panel-tags" v-if="parseTags(panelData.tags).length">
            <span v-for="tag in parseTags(panelData.tags)" :key="tag" class="tag-chip">{{ tag }}</span>
          </div>
        </div>

        <!-- 智能审核辅助 -->
        <div class="panel-section" v-if="panelAudit">
          <h4 class="section-title">
            智能审核
            <span class="risk-badge" :class="'risk-' + panelAudit.riskLevel.toLowerCase()">
              {{ panelAudit.riskLevel === 'HIGH' ? '高风险' : panelAudit.riskLevel === 'MEDIUM' ? '中风险' : '低风险' }}
            </span>
          </h4>

          <!-- 敏感词 -->
          <div class="audit-item" v-if="panelAudit.hasSensitiveWords">
            <span class="audit-icon">🔴</span>
            <div class="audit-text">
              <strong>敏感词：</strong>
              <span v-for="w in panelAudit.sensitiveWords" :key="w" class="sensitive-word">{{ w }}</span>
            </div>
          </div>

          <!-- 相似度 -->
          <div class="audit-item" v-if="panelAudit.hasHighSimilarity">
            <span class="audit-icon">🟡</span>
            <div class="audit-text">
              <strong>高度相似：</strong>
              <div v-for="s in panelAudit.similarTravelogues" :key="s.id" class="similar-item">
                #{{ s.id }} {{ s.title }} ({{ s.similarity }}%)
              </div>
            </div>
          </div>

          <!-- 景点失效 -->
          <div class="audit-item" v-if="panelAudit.hasInvalidSpots">
            <span class="audit-icon">🔵</span>
            <div class="audit-text">
              <strong>失效关联：</strong>{{ panelAudit.invalidSpots.join(', ') }}
            </div>
          </div>

          <!-- 图片警告 -->
          <div class="audit-item" v-if="panelAudit.hasImageWarnings">
            <span class="audit-icon">🟠</span>
            <div class="audit-text">
              <strong>图片问题：</strong>{{ panelAudit.imageWarnings.join(', ') }}
            </div>
          </div>

          <div class="audit-item" v-if="panelAudit.riskLevel === 'LOW' && !panelAudit.hasSensitiveWords && !panelAudit.hasHighSimilarity">
            <span class="audit-icon">✅</span>
            <div class="audit-text">未检测到异常</div>
          </div>
        </div>

        <!-- 内容预览 -->
        <div class="panel-section">
          <h4 class="section-title">内容预览</h4>
          <div class="panel-content-html" v-html="sanitizeHtml(panelData.content, 'rich')" />
        </div>

        <!-- 图片轮播 -->
        <div class="panel-section" v-if="panelData.images?.length > 1">
          <h4 class="section-title">图片 ({{ panelData.images.length }})</h4>
          <div class="panel-images">
            <img v-for="(img, idx) in panelData.images" :key="idx" :src="assetUrl(img)" class="panel-image" />
          </div>
        </div>

        <!-- 操作栏 -->
        <div class="panel-actions">
          <button class="btn-action btn-approve" @click="handleAudit(panelData.id, 'approve')">✓ 通过</button>
          <button class="btn-action btn-reject" @click="showRejectDialog(panelData.id)">✗ 驳回</button>
          <button class="btn-action btn-pending" @click="handleAudit(panelData.id, 'pending')">标记待定</button>
        </div>
      </div>
    </el-drawer>

    <!-- 驳回原因对话框 -->
    <el-dialog v-model="rejectDialogVisible" title="驳回原因" width="460px">
      <div class="reject-reasons">
        <div
          v-for="r in rejectTemplates"
          :key="r"
          class="reject-template"
          :class="{ selected: rejectReason === r }"
          @click="rejectReason = r"
        >
          {{ r }}
        </div>
      </div>
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="3"
        placeholder="选择预设原因或自定义输入..."
        style="margin-top: 12px;"
      />
      <template #footer>
        <button class="btn-action btn-pending" @click="rejectDialogVisible = false">取消</button>
        <button class="btn-action btn-reject" @click="confirmReject">确认驳回</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import request from '@tourist/api/request'
import { sanitizeHtml } from '@tourist/api/sanitize'
import { ElMessage, ElMessageBox } from 'element-plus'

// 管理端 base 为 /admin/，数据里的 /images、/cultures 等静态路径需要补前缀
const assetUrl = (url) => {
  if (!url || typeof url !== 'string' || !url.startsWith('/')) return url
  if (!/^\/(images|cultures|foods|icons)\//.test(url)) return url
  if (url.startsWith(import.meta.env.BASE_URL)) return url
  return import.meta.env.BASE_URL.replace(/\/$/, '') + url
}

// ========== 状态 ==========
const travelogues = ref([])
const stats = ref({})
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(20)
const loading = ref(false)
const selectedIds = ref([])

// 筛选条件
const filterStatus = ref('')
const filterKeyword = ref('')
const filterTag = ref('')
const filterStartDate = ref('')
const filterEndDate = ref('')
const tagOptions = ref([])

// 侧边面板
const panelVisible = ref(false)
const panelData = ref(null)
const panelAudit = ref(null)

// 驳回对话框
const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const rejectTargetId = ref(null)
const rejectTemplates = [
  '内容与旅游主题无关',
  '包含广告或推广信息',
  '内容质量过低，缺乏实质性信息',
  '包含敏感或违规内容',
  '涉嫌抄袭或搬运他人内容',
  '图片与内容不匹配'
]

// 统计卡片配置
const statCards = [
  { key: 'pending', label: '待审核', color: '#F28F3B', filter: 'PENDING' },
  { key: 'published', label: '已通过', color: '#2A9D8F', filter: 'PUBLISHED' },
  { key: 'rejected', label: '已驳回', color: '#C8553D', filter: 'REJECTED' },
  { key: 'total', label: '全部', color: '#6B6560', filter: '' }
]

// ========== 数据获取 ==========
async function fetchStats() {
  try {
    const res = await request.get('/admin/travelogues/stats')
    stats.value = res.data || {}
  } catch (e) {
    // 静默
  }
}

async function fetchData(page) {
  if (page) pageNum.value = page
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    if (filterStatus.value) params.status = filterStatus.value
    if (filterKeyword.value) params.keyword = filterKeyword.value
    if (filterTag.value) params.tag = filterTag.value
    if (filterStartDate.value) params.startDate = filterStartDate.value
    if (filterEndDate.value) params.endDate = filterEndDate.value

    const res = await request.get('/admin/travelogues', { params })
    const data = res.data
    travelogues.value = (data?.rows || data || []).map(item => ({
      ...item,
      _audit: null
    }))
    total.value = data?.total || travelogues.value.length

    // 为每个游记获取审核信息
    for (const item of travelogues.value) {
      fetchItemAudit(item)
    }
  } catch (e) {
    ElMessage.error('加载游记列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchItemAudit(item) {
  try {
    const res = await request.get(`/admin/travelogues/${item.id}`)
    if (res.data?.audit) {
      item._audit = {
        ...res.data.audit,
        maxSimilarity: res.data.audit.similarTravelogues?.length
          ? Math.max(...res.data.audit.similarTravelogues.map(s => s.similarity))
          : 0
      }
    }
  } catch (e) {
    // 静默
  }
}

// ========== 筛选操作 ==========
function toggleStatusFilter(status) {
  filterStatus.value = filterStatus.value === status ? '' : status
  fetchData(1)
}

function resetFilters() {
  filterStatus.value = ''
  filterKeyword.value = ''
  filterTag.value = ''
  filterStartDate.value = ''
  filterEndDate.value = ''
  fetchData(1)
}

// ========== 审核操作 ==========
async function handleAudit(id, action) {
  try {
    await request.put(`/admin/travelogues/${id}/${action}`)
    ElMessage.success(action === 'approve' ? '已通过' : action === 'reject' ? '已驳回' : '已标记待定')
    fetchData()
    fetchStats()
    if (panelData.value?.id === id && action === 'approve') {
      // 通过后自动加载下一条待审
      loadNextPending()
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

function showRejectDialog(id) {
  rejectTargetId.value = id
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

async function confirmReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请输入驳回原因')
    return
  }
  try {
    await request.put(`/admin/travelogues/${rejectTargetId.value}/reject`, { reason: rejectReason.value })
    ElMessage.success('已驳回')
    rejectDialogVisible.value = false
    fetchData()
    fetchStats()
  } catch (e) {
    ElMessage.error('驳回失败')
  }
}

async function handleDelete(item) {
  try {
    await ElMessageBox.confirm(
      `确定要删除游记「${item.title}」吗？此操作不可恢复。`,
      '确认删除',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    await request.delete(`/admin/travelogues/${item.id}`)
    ElMessage.success('已删除')
    fetchData()
    fetchStats()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// ========== 批量操作 ==========
function toggleSelect(id) {
  const idx = selectedIds.value.indexOf(id)
  if (idx >= 0) selectedIds.value.splice(idx, 1)
  else selectedIds.value.push(id)
}

async function handleBatch(action) {
  if (selectedIds.value.length === 0) return
  const label = action === 'approve' ? '通过' : action === 'reject' ? '驳回' : action
  try {
    await ElMessageBox.confirm(
      `确定要批量${label} ${selectedIds.value.length} 篇游记吗？`,
      '批量操作',
      { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' }
    )
    await request.post('/admin/travelogues/batch', { ids: selectedIds.value, action })
    ElMessage.success(`已批量${label}`)
    selectedIds.value = []
    fetchData()
    fetchStats()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('批量操作失败')
  }
}

// ========== 侧边面板 ==========
async function openPanel(item) {
  panelData.value = item
  panelAudit.value = item._audit
  panelVisible.value = true
  // 重新获取详细审核信息
  try {
    const res = await request.get(`/admin/travelogues/${item.id}`)
    if (res.data) {
      panelData.value = { ...panelData.value, ...res.data.travelogue }
      panelAudit.value = res.data.audit
    }
  } catch (e) {
    // 静默
  }
}

function closePanel() {
  panelVisible.value = false
  panelData.value = null
  panelAudit.value = null
}

function loadNextPending() {
  const pending = travelogues.value.find(t => t.status === 'PENDING' || t.status === 'DRAFT')
  if (pending) {
    openPanel(pending)
  } else {
    closePanel()
  }
}

// ========== 工具函数 ==========
function statusClass(status) {
  return { PUBLISHED: 'status-success', REJECTED: 'status-danger', PENDING: 'status-warning', DRAFT: 'status-info' }[status] || 'status-info'
}

function statusLabel(status) {
  return { PUBLISHED: '已通过', REJECTED: '已驳回', PENDING: '待审核', DRAFT: '草稿' }[status] || status
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return dateStr.replace('T', ' ').substring(0, 16)
}

function parseTags(tags) {
  if (!tags) return []
  try {
    const parsed = JSON.parse(tags)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return typeof tags === 'string' ? tags.split(',').map(s => s.trim()).filter(Boolean) : []
  }
}

// ========== 生命周期 ==========
onMounted(() => {
  fetchStats()
  fetchData(1)
})
</script>

<style scoped>
/* ========== 入场动画 ========== */
@keyframes revealUp {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.travelogue-manage {
  --primary: #C8553D;
  --accent: #F28F3B;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  padding-bottom: 32px;
}

/* ========== 页面头部 ========== */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 24px;
  animation: revealUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
}

.page-header-left { display: flex; flex-direction: column; gap: 4px; }
.page-title {
  font-family: var(--font-display);
  font-size: 28px;
  color: #1A1614;
  margin: 0;
  position: relative;
}
.page-title::after {
  content: '';
  position: absolute;
  bottom: -6px;
  left: 0;
  width: 40px;
  height: 3px;
  border-radius: 2px;
  background: linear-gradient(90deg, var(--primary), var(--accent));
}
.page-subtitle {
  font-family: var(--font-body);
  font-size: 14px;
  color: #8A8580;
  margin-top: 10px;
}
.page-header-right { display: flex; gap: 10px; }

/* ========== 统计看板 ========== */
.stats-bar {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
  animation: revealUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) 0.05s both;
}
.stat-card {
  background: #fff;
  border-radius: 14px;
  padding: 20px;
  border: 1px solid rgba(0, 0, 0, 0.04);
  cursor: pointer;
  transition: all 0.25s;
  position: relative;
  overflow: hidden;
}
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 8px 24px rgba(0,0,0,0.06); }
.stat-card.active { border-color: var(--primary); box-shadow: 0 0 0 2px rgba(200,85,61,0.12); }
.stat-accent { position: absolute; left: 0; top: 0; bottom: 0; width: 4px; opacity: 0.6; }
.stat-card.active .stat-accent { opacity: 1; }
.stat-num { font-family: var(--font-display); font-size: 30px; color: #1A1614; display: block; }
.stat-label { font-family: var(--font-body); font-size: 13px; color: #8A8580; }

/* ========== 筛选栏 ========== */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  animation: revealUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) 0.1s both;
}
.filter-left { display: flex; gap: 10px; flex-wrap: wrap; flex: 1; }
.filter-input {
  font-family: var(--font-body);
  font-size: 14px;
  padding: 8px 14px;
  border: 1px solid rgba(0,0,0,0.08);
  border-radius: 10px;
  outline: none;
  background: #fff;
  min-width: 160px;
  transition: border-color 0.2s;
}
.filter-input:focus { border-color: var(--primary); }
.filter-select {
  font-family: var(--font-body);
  font-size: 14px;
  padding: 8px 14px;
  border: 1px solid rgba(0,0,0,0.08);
  border-radius: 10px;
  outline: none;
  background: #fff;
  cursor: pointer;
}
.btn-reset {
  font-family: var(--font-body);
  font-size: 13px;
  padding: 8px 16px;
  border: 1px solid rgba(0,0,0,0.1);
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  color: #6B6560;
  transition: all 0.2s;
}
.btn-reset:hover { background: #F8F7F5; }

/* ========== 卡片列表 ========== */
.card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  animation: revealUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) 0.15s both;
}
.card-item {
  display: flex;
  align-items: center;
  gap: 16px;
  background: #fff;
  border-radius: 14px;
  padding: 16px;
  border: 1px solid rgba(0,0,0,0.04);
  transition: all 0.25s;
  cursor: pointer;
}
.card-item:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.05); }
.card-item.selected { border-color: var(--primary); background: rgba(200,85,61,0.02); }

.card-checkbox {
  width: 18px;
  height: 18px;
  accent-color: var(--primary);
  cursor: pointer;
  flex-shrink: 0;
}

.card-thumb {
  width: 100px;
  height: 72px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  position: relative;
  background: #F8F7F5;
}
.card-thumb img { width: 100%; height: 100%; object-fit: cover; }
.thumb-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-body);
  font-size: 12px;
  color: #B0A8A0;
}
.ai-badge {
  position: absolute;
  top: 4px;
  right: 4px;
  background: rgba(123,104,238,0.9);
  color: #fff;
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.card-body { flex: 1; min-width: 0; }
.card-title-row { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.card-title {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: #1A1614;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
.card-meta {
  font-family: var(--font-body);
  font-size: 13px;
  color: #8A8580;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.card-dot { opacity: 0.4; }

.card-tags { display: flex; gap: 6px; margin-bottom: 6px; flex-wrap: wrap; }
.tag-chip {
  font-family: var(--font-body);
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 100px;
  background: rgba(0,0,0,0.04);
  color: #6B6560;
}

.card-warnings { display: flex; gap: 6px; flex-wrap: wrap; }
.warn-badge {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 100px;
}
.warn-danger { color: #C8553D; background: rgba(200,85,61,0.08); }
.warn-warn { color: #B8860B; background: rgba(184,134,11,0.08); }
.warn-info { color: #457B9D; background: rgba(69,123,157,0.08); }

/* 状态标签 */
.card-status {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 100px;
  flex-shrink: 0;
  white-space: nowrap;
}
.status-success { color: #2A9D8F; background: rgba(42,157,143,0.08); }
.status-danger { color: #C8553D; background: rgba(200,85,61,0.08); }
.status-warning { color: #B8860B; background: rgba(184,134,11,0.08); }
.status-info { color: #6B6560; background: rgba(0,0,0,0.05); }

/* 操作按钮 */
.card-actions { display: flex; gap: 8px; flex-shrink: 0; }
.btn-action {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  padding: 6px 14px;
  border-radius: 8px;
  border: 1px solid;
  cursor: pointer;
  transition: all 0.2s;
  background: #fff;
}
.btn-approve { color: #2A9D8F; border-color: rgba(42,157,143,0.2); }
.btn-approve:hover { background: #2A9D8F; color: #fff; }
.btn-reject { color: #C8553D; border-color: rgba(200,85,61,0.2); }
.btn-reject:hover { background: #C8553D; color: #fff; }
.btn-pending { color: #B8860B; border-color: rgba(184,134,11,0.2); }
.btn-pending:hover { background: #B8860B; color: #fff; }
.btn-delete { color: #6B6560; border-color: rgba(0,0,0,0.1); }
.btn-delete:hover { background: #6B6560; color: #fff; }

.btn-batch, .btn-batch-reject {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  padding: 8px 20px;
  border-radius: 10px;
  border: none;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-batch { background: #2A9D8F; color: #fff; }
.btn-batch:hover { background: #238b7e; }
.btn-batch:disabled { background: #ccc; cursor: not-allowed; }
.btn-batch-reject { background: #C8553D; color: #fff; }
.btn-batch-reject:hover { background: #b0492f; }
.btn-batch-reject:disabled { background: #ccc; cursor: not-allowed; }

.empty-state {
  text-align: center;
  padding: 48px;
  font-family: var(--font-body);
  font-size: 14px;
  color: #8A8580;
}

/* ========== 分页 ========== */
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* ========== 侧边面板 ========== */
.panel-content { padding: 0 4px; }
.panel-preview { margin-bottom: 24px; }
.panel-cover {
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 16px;
}
.panel-cover img { width: 100%; display: block; }
.panel-title {
  font-family: var(--font-display);
  font-size: 20px;
  color: #1A1614;
  margin: 0 0 8px;
}
.panel-meta {
  font-family: var(--font-body);
  font-size: 13px;
  color: #8A8580;
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}
.panel-tags { display: flex; gap: 6px; flex-wrap: wrap; }

.panel-section {
  margin-bottom: 24px;
  padding-top: 20px;
  border-top: 1px solid rgba(0,0,0,0.06);
}
.section-title {
  font-family: var(--font-display);
  font-size: 15px;
  color: #1A1614;
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 10px;
}
.risk-badge {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  padding: 2px 10px;
  border-radius: 100px;
}
.risk-high { color: #C8553D; background: rgba(200,85,61,0.08); }
.risk-medium { color: #B8860B; background: rgba(184,134,11,0.08); }
.risk-low { color: #2A9D8F; background: rgba(42,157,143,0.08); }

.audit-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  font-family: var(--font-body);
  font-size: 13px;
  color: #4A4540;
}
.audit-icon { flex-shrink: 0; font-size: 16px; }
.audit-text strong { color: #1A1614; }
.sensitive-word {
  display: inline-block;
  margin: 0 4px;
  padding: 1px 6px;
  background: rgba(200,85,61,0.08);
  color: #C8553D;
  border-radius: 4px;
  font-weight: 600;
}
.similar-item {
  font-size: 12px;
  color: #8A8580;
  margin-top: 4px;
}

.panel-content-html {
  font-family: var(--font-body);
  font-size: 14px;
  color: #4A4540;
  line-height: 1.7;
  max-height: 300px;
  overflow-y: auto;
}
.panel-content-html :deep(img) {
  max-width: 100%;
  border-radius: 8px;
}

.panel-images {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}
.panel-image {
  width: 100%;
  aspect-ratio: 4/3;
  object-fit: cover;
  border-radius: 8px;
  cursor: pointer;
}

.panel-actions {
  display: flex;
  gap: 10px;
  padding-top: 20px;
  border-top: 1px solid rgba(0,0,0,0.06);
}

/* ========== 驳回原因 ========== */
.reject-reasons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.reject-template {
  font-family: var(--font-body);
  font-size: 13px;
  padding: 6px 14px;
  border: 1px solid rgba(0,0,0,0.1);
  border-radius: 100px;
  cursor: pointer;
  transition: all 0.2s;
}
.reject-template:hover,
.reject-template.selected {
  border-color: var(--primary);
  color: var(--primary);
  background: rgba(200,85,61,0.04);
}

/* ========== 响应式 ========== */
@media (max-width: 1024px) {
  .stats-bar { grid-template-columns: repeat(2, 1fr); }
  .card-actions { flex-wrap: wrap; }
}
@media (max-width: 768px) {
  .page-header { flex-direction: column; gap: 12px; align-items: flex-start; }
  .stats-bar { grid-template-columns: repeat(2, 1fr); }
  .filter-bar { flex-direction: column; }
  .filter-left { flex-direction: column; }
  .card-item { flex-wrap: wrap; }
  .card-thumb { width: 80px; height: 56px; }
}
</style>
