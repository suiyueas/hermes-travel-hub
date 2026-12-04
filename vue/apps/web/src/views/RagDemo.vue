<template>
  <div class="rag-page">
    <header class="page-head">
      <div class="head-label"><span class="label-line" /><span class="label-text">Knowledge Retrieval</span></div>
      <h1 class="page-title">{{ t('page.rag') }}</h1>
      <p class="page-desc">直接检索本地景点 / 美食 / 文化 / 游记知识库，展示命中片段与相关度分数</p>
      <div class="demo-notice">与 AI 导游不同：本页只做检索与摘录，不生成新内容</div>
    </header>

    <div class="ask-panel">
      <div class="ask-input-row">
        <input
          v-model="query"
          type="text"
          placeholder="例如：杭州西湖 的历史文化"
          @keyup.enter="ask"
        />
        <button :disabled="loading || !query.trim()" @click="ask">{{ loading ? '检索中...' : '检索' }}</button>
      </div>
      <div class="sample-questions">
        <button v-for="q in samples" :key="q" @click="query = q; ask()">{{ q }}</button>
      </div>
    </div>

    <div v-if="answer" class="answer-card">
      <div class="card-title">📄 摘录回答</div>
      <p class="answer-text">{{ answer }}</p>
    </div>

    <div v-if="documents.length" class="docs-section">
      <div class="docs-header">
        <h2>命中文档 <small>{{ documents.length }} 条</small></h2>
        <span>分数为向量相似度或关键词命中估算，越高越相关</span>
      </div>
      <div v-for="(doc, idx) in documents" :key="doc.id || idx" class="doc-card" @click="goDetail(doc)">
        <div class="doc-head">
          <span class="doc-type" :class="doc.docType">{{ typeLabel(doc.docType) }}</span>
          <strong class="doc-title">{{ doc.title }}</strong>
          <span class="doc-score">相关度 {{ formatScore(doc.score) }}</span>
        </div>
        <div class="score-bar"><div :style="{ width: scorePercent(doc.score) + '%' }" /></div>
        <p class="doc-snippet">{{ doc.summary || truncate(doc.content, 180) || '暂无摘要' }}</p>
        <div class="doc-meta">
          <span v-if="doc.rating">★ {{ doc.rating }}</span>
          <span v-if="doc.favoriteCount">{{ doc.favoriteCount }} 收藏</span>
          <span v-if="doc.viewCount">{{ doc.viewCount }} 浏览</span>
          <span class="doc-link">查看详情 →</span>
        </div>
      </div>
    </div>

    <div v-else-if="searched && !loading" class="empty-state">没有命中知识库文档，换个关键词试试</div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { askKnowledgeBase } from '@tourist/api/rag'
const { t } = useI18n()

const router = useRouter()
const query = ref('')
const answer = ref('')
const documents = ref([])
const loading = ref(false)
const searched = ref(false)

const samples = ['西湖历史文化', '杭州美食推荐', '非遗传统技艺', '亲子游景点']

const TYPE_LABELS = {
  spot: '景点', food: '美食', culture: '文化',
  review: '点评', travelogue: '游记'
}
const TYPE_ROUTES = {
  spot: '/spots', food: '/foods', culture: '/cultures', travelogue: '/travelogues'
}

function typeLabel(type) {
  return TYPE_LABELS[type] || type || '知识'
}

function formatScore(score) {
  if (score === null || score === undefined) return '—'
  return Number(score).toFixed(2)
}

function scorePercent(score) {
  if (score === null || score === undefined) return 0
  const value = Number(score)
  return Math.max(2, Math.min(100, value <= 1 ? value * 100 : value))
}

function truncate(text, length) {
  if (!text) return ''
  return text.length > length ? text.slice(0, length) + '…' : text
}

function goDetail(doc) {
  const base = TYPE_ROUTES[doc.docType]
  if (base && doc.entityId) router.push(`${base}/${doc.entityId}`)
}

async function ask() {
  if (!query.value.trim() || loading.value) return
  loading.value = true
  searched.value = true
  try {
    const res = await askKnowledgeBase(query.value.trim(), 5)
    answer.value = res.data?.answer || ''
    documents.value = res.data?.documents || []
  } catch {
    answer.value = ''
    documents.value = []
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.rag-page { --primary: #7B68EE; max-width: 1200px; margin: 0 auto; padding: 0 24px 80px; font-family: -apple-system, 'Noto Serif SC', Georgia, serif; }
.page-head { padding: 32px 0 24px; }
.head-label { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.label-line { width: 28px; height: 2px; background: var(--primary); }
.label-text { font-size: 12px; font-weight: 600; letter-spacing: .18em; color: var(--primary); }
.page-title { font-size: 32px; color: #1A1614; margin: 0 0 6px; }
.page-desc { color: #9A9590; font-size: 14px; margin: 0 0 10px; }
.demo-notice { display: inline-block; padding: 6px 12px; border-radius: 100px; background: rgba(123,104,238,.1); color: var(--primary); font-size: 12px; }

.ask-panel { padding: 20px; background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 18px; margin-bottom: 20px; }
.ask-input-row { display: flex; gap: 10px; }
.ask-input-row input { flex: 1; padding: 12px 16px; border: 1.5px solid rgba(0,0,0,.1); border-radius: 100px; outline: none; font-size: 14px; }
.ask-input-row input:focus { border-color: var(--primary); }
.ask-input-row button { padding: 12px 28px; border: none; border-radius: 100px; background: var(--primary); color: #fff; font-size: 14px; cursor: pointer; }
.ask-input-row button:disabled { background: #C9C4E8; cursor: default; }
.sample-questions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
.sample-questions button { padding: 5px 12px; border: 1px solid rgba(0,0,0,.08); border-radius: 100px; background: #FAF8FF; color: #5A5550; font-size: 12px; cursor: pointer; }
.sample-questions button:hover { border-color: var(--primary); color: var(--primary); }

.answer-card { padding: 20px; background: #F7F5FF; border-radius: 16px; margin-bottom: 24px; }
.card-title { font-weight: 600; font-size: 14px; color: var(--primary); margin-bottom: 10px; }
.answer-text { white-space: pre-line; line-height: 1.8; font-size: 14px; color: #3A3545; margin: 0; }

.docs-header { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.docs-header h2 { font-size: 20px; margin: 0; }
.docs-header small { font-size: 12px; color: #9A9590; font-weight: 400; }
.docs-header span { font-size: 12px; color: #9A9590; }
.doc-card { padding: 16px 18px; background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 14px; margin-bottom: 10px; cursor: pointer; transition: box-shadow .2s, transform .2s; }
.doc-card:hover { transform: translateY(-2px); box-shadow: 0 8px 20px rgba(123,104,238,.12); }
.doc-head { display: flex; align-items: center; gap: 10px; }
.doc-type { padding: 3px 10px; border-radius: 100px; background: rgba(123,104,238,.1); color: var(--primary); font-size: 11px; }
.doc-type.spot { background: rgba(42,157,143,.12); color: #2A9D8F; }
.doc-type.food { background: rgba(242,143,59,.14); color: #C97B27; }
.doc-title { flex: 1; font-size: 15px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.doc-score { font-size: 12px; color: var(--primary); font-weight: 600; }
.score-bar { height: 4px; border-radius: 4px; background: #EFECF9; margin: 10px 0; overflow: hidden; }
.score-bar > div { height: 100%; background: var(--primary); border-radius: 4px; }
.doc-snippet { font-size: 13px; line-height: 1.7; color: #5A5550; margin: 0 0 10px; }
.doc-meta { display: flex; gap: 14px; font-size: 12px; color: #9A9590; }
.doc-link { margin-left: auto; color: var(--primary); }
.empty-state { text-align: center; padding: 60px 0; color: #9A9590; }
</style>
