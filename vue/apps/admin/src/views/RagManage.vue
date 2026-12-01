<template>
  <div class="rag-manage">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">知识库管理</h2>
        <span class="page-subtitle">检索增强生成（RAG）知识文档，由景点 / 美食 / 文化 / 游记内容同步生成</span>
      </div>
      <div class="header-right">
        <button class="btn-secondary" :disabled="syncing" @click="handleSyncAll">
          {{ syncing ? '同步中...' : '🔄 全量同步' }}
        </button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards" v-if="stats">
      <div class="stat-card total">
        <span class="stat-num">{{ stats.total || 0 }}</span>
        <span class="stat-label">知识文档总数</span>
      </div>
      <div class="stat-card" v-for="t in typeCards" :key="t.value">
        <span class="stat-num">{{ t.count }}</span>
        <span class="stat-label">{{ t.label }}</span>
      </div>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <select v-model="filterType" class="filter-select" @change="loadData">
        <option value="">全部类型</option>
        <option v-for="t in typeOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
      </select>
      <div class="search-box">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="keyword" placeholder="搜索标题、摘要..." @keyup.enter="loadData" />
      </div>
      <button class="btn-search" @click="loadData">搜索</button>
    </div>

    <!-- 检索测试 -->
    <div class="test-panel">
      <div class="test-head">🔍 检索测试 <span>输入问题，查看知识库实际命中的片段</span></div>
      <div class="test-input-row">
        <input v-model="testQuery" placeholder="例如：西湖历史文化" @keyup.enter="runSearch" />
        <button :disabled="searching || !testQuery.trim()" @click="runSearch">{{ searching ? '检索中...' : '检索' }}</button>
      </div>
      <div v-if="searchResults.length" class="test-results">
        <div v-for="(doc, i) in searchResults" :key="doc.id || i" class="test-result">
          <div class="tr-head">
            <span class="type-tag" :class="doc.docType">{{ typeLabel(doc.docType) }}</span>
            <strong>{{ doc.title }}</strong>
            <span class="score">相关度 {{ formatScore(doc.score) }}</span>
          </div>
          <p>{{ truncate(doc.summary || doc.content, 120) }}</p>
        </div>
      </div>
      <div v-else-if="searched && !searching" class="test-empty">没有命中文档，换个关键词试试</div>
    </div>

    <!-- 文档列表 -->
    <div class="table-wrapper">
      <table class="data-table">
        <thead>
          <tr>
            <th style="width:60px">ID</th>
            <th style="width:90px">类型</th>
            <th>标题</th>
            <th>摘要</th>
            <th style="width:80px">评分</th>
            <th style="width:90px">浏览</th>
            <th style="width:150px">更新时间</th>
            <th style="width:90px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in documents" :key="row.id">
            <td class="cell-id">#{{ row.id }}</td>
            <td><span class="type-tag" :class="row.docType">{{ typeLabel(row.docType) }}</span></td>
            <td><span class="item-name">{{ row.title }}</span><span class="entity-id">实体 #{{ row.entityId }}</span></td>
            <td><div class="summary-cell">{{ truncate(row.summary || row.content, 60) }}</div></td>
            <td>{{ row.rating || '-' }}</td>
            <td>{{ row.viewCount || 0 }}</td>
            <td class="cell-time">{{ formatTime(row.updatedAt) }}</td>
            <td>
              <button class="action-btn" @click="resync(row)">重新同步</button>
            </td>
          </tr>
          <tr v-if="!loading && documents.length === 0"><td colspan="8" class="empty-row">暂无知识文档，点击「全量同步」开始生成</td></tr>
        </tbody>
      </table>
    </div>

    <div class="pagination" v-if="total > pageSize">
      <button :disabled="pageNum <= 1" @click="pageNum--; loadData()">上一页</button>
      <span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span>
      <button :disabled="pageNum >= totalPages" @click="pageNum++; loadData()">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getRagDocuments, getRagStats, syncAllRag, syncRagEntity, searchRag
} from '@tourist/api/rag'

const TYPE_LABELS = {
  spot: '景点', food: '美食', culture: '文化', review: '点评', travelogue: '游记'
}
const typeOptions = Object.entries(TYPE_LABELS).map(([value, label]) => ({ value, label }))
function typeLabel(t) { return TYPE_LABELS[t] || t || '知识' }

const documents = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 20
const loading = ref(false)
const syncing = ref(false)
const filterType = ref('')
const keyword = ref('')
const stats = ref(null)

const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
const typeCards = computed(() => {
  if (!stats.value?.byType) return []
  return stats.value.byType.map(t => ({
    value: t.docType,
    label: typeLabel(t.docType),
    count: t.count
  }))
})

function truncate(text, len) {
  if (!text) return ''
  return text.length > len ? text.slice(0, len) + '…' : text
}
function formatTime(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}
function formatScore(score) {
  if (score === null || score === undefined) return '—'
  return Number(score).toFixed(2)
}

async function loadData() {
  loading.value = true
  try {
    const res = await getRagDocuments({
      pageNum: pageNum.value,
      pageSize,
      docType: filterType.value || undefined,
      keyword: keyword.value || undefined
    })
    if (res.data) {
      documents.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    const res = await getRagStats()
    stats.value = res.data
  } catch (e) {
    console.error(e)
  }
}

async function handleSyncAll() {
  syncing.value = true
  try {
    const res = await syncAllRag()
    const result = res.data?.result || {}
    const parts = Object.entries(result).map(([k, v]) => `${typeLabel(k)} +${v}`).join('，')
    ElMessage.success(`同步完成${parts ? '：' + parts : ''}，耗时 ${res.data?.durationMs || 0}ms`)
    await Promise.all([loadStats(), loadData()])
  } catch {
    ElMessage.error('同步失败')
  } finally {
    syncing.value = false
  }
}

async function resync(row) {
  try {
    await syncRagEntity(row.docType, row.entityId)
    ElMessage.success('已重新同步')
    await Promise.all([loadStats(), loadData()])
  } catch {
    ElMessage.error('同步失败')
  }
}

const testQuery = ref('')
const searchResults = ref([])
const searching = ref(false)
const searched = ref(false)
async function runSearch() {
  if (!testQuery.value.trim() || searching.value) return
  searching.value = true
  searched.value = true
  try {
    const res = await searchRag(testQuery.value.trim(), 5)
    searchResults.value = res.data?.documents || []
  } catch {
    searchResults.value = []
  } finally {
    searching.value = false
  }
}

onMounted(() => { loadStats(); loadData() })
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(16px); } to { opacity: 1; transform: translateY(0); } }
.rag-manage { --primary: #C8553D; padding-bottom: 32px; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; animation: revealUp .5s both; }
.page-title { font-size: 26px; color: #1A1614; margin: 0 0 6px; }
.page-subtitle { font-size: 13px; color: #8A8580; }
.header-right { display: flex; gap: 10px; }
.btn-secondary, .btn-search { padding: 9px 18px; border-radius: 10px; border: 1px solid rgba(0,0,0,.12); background: #fff; font-size: 13px; color: #1A1614; cursor: pointer; }
.btn-secondary:hover, .btn-search:hover { border-color: var(--primary); color: var(--primary); }
.btn-secondary:disabled { opacity: .5; cursor: not-allowed; }
.btn-search { background: var(--primary); color: #fff; border-color: var(--primary); }
.btn-search:hover { background: #B9472F; color: #fff; }

.stat-cards { display: flex; gap: 14px; flex-wrap: wrap; margin-bottom: 20px; animation: revealUp .5s .05s both; }
.stat-card { min-width: 110px; padding: 16px 20px; background: #fff; border-radius: 12px; border: 1px solid rgba(0,0,0,.05); display: flex; flex-direction: column; gap: 4px; }
.stat-card.total { border-left: 3px solid var(--primary); }
.stat-num { font-size: 24px; font-weight: 700; color: var(--primary); }
.stat-label { font-size: 12px; color: #8A8580; }

.filter-bar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; flex-wrap: wrap; animation: revealUp .5s .1s both; }
.filter-select { padding: 9px 14px; border-radius: 10px; border: 1px solid rgba(0,0,0,.1); background: #fff; font-size: 13px; color: #1A1614; outline: none; }
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 180px; max-width: 320px; background: #fff; border: 1px solid rgba(0,0,0,.1); border-radius: 10px; padding: 9px 14px; }
.search-box svg { color: #8A8580; }
.search-box input { flex: 1; border: none; outline: none; font-size: 13px; background: transparent; }

.test-panel { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,.05); padding: 18px 20px; margin-bottom: 20px; animation: revealUp .5s .15s both; }
.test-head { font-size: 14px; font-weight: 600; color: #1A1614; margin-bottom: 12px; }
.test-head span { font-weight: 400; font-size: 12px; color: #9A9590; margin-left: 8px; }
.test-input-row { display: flex; gap: 8px; }
.test-input-row input { flex: 1; padding: 9px 14px; border: 1px solid rgba(0,0,0,.1); border-radius: 8px; font-size: 13px; outline: none; }
.test-input-row button { padding: 9px 20px; border: none; border-radius: 8px; background: var(--primary); color: #fff; font-size: 13px; cursor: pointer; }
.test-input-row button:disabled { opacity: .5; cursor: not-allowed; }
.test-results { margin-top: 14px; display: flex; flex-direction: column; gap: 8px; }
.test-result { padding: 10px 12px; border-radius: 8px; background: #FAF9F7; }
.tr-head { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.tr-head .score { margin-left: auto; color: #F28F3B; font-size: 12px; }
.test-result p { margin: 6px 0 0; font-size: 12px; color: #6A6560; }
.test-empty { margin-top: 14px; text-align: center; color: #9A9590; font-size: 13px; padding: 16px 0; }

.type-tag { display: inline-block; padding: 3px 9px; border-radius: 6px; font-size: 11px; background: rgba(42,157,143,.12); color: #2A9D8F; }
.type-tag.food { background: rgba(242,143,59,.14); color: #C97B27; }
.type-tag.culture { background: rgba(123,104,238,.12); color: #7B68EE; }
.type-tag.review, .type-tag.travelogue { background: rgba(200,85,61,.1); color: var(--primary); }

.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,.04); overflow-x: auto; animation: revealUp .5s .2s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 880px; }
.data-table th { text-align: left; padding: 13px 16px; font-size: 12px; color: #8A8580; background: #FAF9F7; border-bottom: 1px solid rgba(0,0,0,.06); }
.data-table td { padding: 12px 16px; font-size: 13px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,.04); }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; }
.cell-time { color: #8A8580; font-size: 12px; white-space: nowrap; }
.item-name { font-weight: 600; }
.entity-id { display: block; font-size: 11px; color: #B0A8A0; margin-top: 2px; }
.summary-cell { max-width: 240px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #6A6560; }
.empty-row { text-align: center; padding: 40px; color: #8A8580; }
.action-btn { padding: 5px 10px; border-radius: 6px; border: 1px solid rgba(0,0,0,.1); background: #fff; font-size: 12px; cursor: pointer; }
.action-btn:hover { border-color: var(--primary); color: var(--primary); }
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; }
.pagination button { padding: 9px 18px; border-radius: 10px; border: 1px solid rgba(0,0,0,.1); background: #fff; font-size: 13px; cursor: pointer; }
.pagination button:disabled { opacity: .4; cursor: not-allowed; }
.page-info { font-size: 13px; color: #8A8580; }
</style>
