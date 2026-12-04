<template>
  <div class="culture-manage">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">文化管理</h2>
        <span class="page-subtitle">共 {{ total }} 条文化</span>
      </div>
      <div class="header-right">
        <button class="btn-ai-batch" :disabled="batching" @click="batchGenerateDetail"><span class="ai-spark">✦</span>{{ batching ? '补全中...' : 'AI 补全介绍' }}</button>
        <button class="btn-add" @click="openDialog()">+ 新增文化</button>
      </div>
    </div>

    <div class="filter-bar">
      <div class="search-box">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="keyword" placeholder="搜索文化标题、地区或传承人..." @keyup.enter="search" />
      </div>
      <select v-model="filterCategory" class="filter-select" @change="search">
        <option value="">全部分类</option>
        <option v-for="c in categoryOptions" :key="c" :value="c">{{ c }}</option>
      </select>
      <select v-model="filterEra" class="filter-select" @change="search">
        <option value="">全部年代</option>
        <option v-for="e in eraOptions" :key="e" :value="e">{{ e }}</option>
      </select>
      <input v-model="filterRegion" class="filter-input" placeholder="地区" @keyup.enter="search" />
      <button class="btn-search" @click="search">搜索</button>
      <button class="btn-reset" @click="resetFilter">重置</button>
    </div>

    <div class="table-wrapper">
      <table class="data-table">
        <thead>
          <tr>
            <th style="width:56px">ID</th>
            <th style="width:64px">图片</th>
            <th style="width:140px">标题</th>
            <th class="hide-sm" style="width:80px">分类</th>
            <th style="width:150px">标签</th>
            <th class="hide-sm" style="width:70px">地区</th>
            <th class="hide-sm" style="width:60px">年代</th>
            <th style="width:130px"><div class="stat-th"><span class="stat-label">浏览</span><b>|</b><span class="stat-label">收藏</span><b>|</b><span class="stat-label">体验</span></div></th>
            <th class="hide-sm" style="width:72px">评分</th>
            <th class="hide-sm" style="width:60px">评价</th>
            <th class="hide-sm" style="width:110px">创建时间</th>
            <th style="width:150px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in cultures" :key="row.id">
            <td class="cell-id">#{{ row.id }}</td>
            <td><img v-if="getImageUrl(row)" :src="getImageUrl(row)" class="thumb-img" /><span v-else class="text-muted">-</span></td>
            <td><span class="item-name">{{ row.title }}</span></td>
            <td class="hide-sm"><span v-if="row.category" class="chip">{{ row.category }}</span><span v-else class="text-muted">-</span></td>
            <td><div class="tags-cell"><span v-for="t in tagList(row)" :key="t" class="mini-tag">{{ t }}</span><span v-if="!tagList(row).length" class="text-muted">-</span></div></td>
            <td class="hide-sm">{{ row.region || '-' }}</td>
            <td class="hide-sm"><span v-if="row.era" class="era-badge">{{ row.era }}</span><span v-else class="text-muted">-</span></td>
            <td><div class="stat-cell"><span class="stat-num">{{ row.views || 0 }}</span><span class="stat-divider">|</span><span class="stat-num hot">{{ row.favoritesCount || 0 }}</span><span class="stat-divider">|</span><span class="stat-num">{{ row.experienceCount || 0 }}</span></div></td>
            <td class="hide-sm"><span class="rating-badge" v-if="row.rating"><span class="star-icon">★</span> {{ row.rating?.toFixed?.(1) || row.rating }}</span><span v-else class="text-muted">-</span></td>
            <td class="hide-sm">{{ row.reviewCount || 0 }}</td>
            <td class="hide-sm cell-time">{{ formatTime(row.createdAt) }}</td>
            <td>
              <div class="action-btns">
                <button class="action-btn" @click="openDetail(row)">详情</button>
                <button class="action-btn edit" @click="editItem(row)">编辑</button>
                <button class="action-btn del" @click="handleDelete(row)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && cultures.length === 0"><td colspan="12" class="empty-row">暂无文化数据</td></tr>
        </tbody>
      </table>
    </div>

    <div class="pagination" v-if="total > pageSize">
      <button :disabled="pageNum <= 1" @click="pageNum--; fetchCultures()">上一页</button>
      <span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span>
      <button :disabled="pageNum >= totalPages" @click="pageNum++; fetchCultures()">下一页</button>
    </div>

    <div v-if="showDialog" class="modal-mask" @click.self="showDialog = false">
      <div class="modal-content modal-lg"><div class="modal-header"><h3>{{ editingId ? '编辑文化' : '新增文化' }}</h3><button class="modal-close" @click="showDialog = false">&times;</button></div>
        <div class="modal-body dialog-body">
          <div class="form-group"><label>标题 <span class="required">*</span></label><input v-model="form.title" placeholder="文化标题" maxlength="100" /></div>
          <div class="form-row">
            <div class="form-group" style="flex:1"><label>分类</label><input v-model="form.category" placeholder="如：非遗、民俗" maxlength="20" /></div>
            <div class="form-group" style="flex:1"><label>地区</label><input v-model="form.region" placeholder="如：浙江" maxlength="20" /></div>
          </div>
          <div class="form-row">
            <div class="form-group" style="flex:1"><label>年代</label><input v-model="form.era" placeholder="如：古代" maxlength="10" /></div>
            <div class="form-group" style="flex:1"><label>状态</label><input v-model="form.status" placeholder="如：活态传承" maxlength="10" /></div>
          </div>
          <div class="form-group"><label>标签</label><input v-model="form.tags" placeholder="多个标签用逗号分隔，如：非遗,传统技艺" maxlength="100" /></div>
          <div class="form-group"><label>传承人</label><input v-model="form.inheritors" placeholder="多个传承人用逗号分隔，如：张三,李四" maxlength="100" /></div>
          <div class="form-group"><label>关联景点 ID</label><input v-model="form.relatedSpots" placeholder="多个景点ID用逗号分隔，如：1,2,3" maxlength="100" /></div>
          <div class="form-group"><label>图片上传</label><div class="image-upload-area"><div v-for="(img, idx) in uploadedImages" :key="idx" class="image-preview"><img :src="assetUrl(img)" /><button class="remove-img-btn" @click="removeImage(idx)">×</button></div><label v-if="uploadedImages.length < 5" class="upload-btn"><input type="file" accept="image/*" hidden @change="handleFileSelect" /><span>+</span></label></div><span v-if="uploading" class="upload-hint">上传中...</span></div>
          <div class="form-group"><label>内容</label><textarea v-model="form.content" rows="4" placeholder="文化内容..." maxlength="2000"></textarea></div>
          <DetailSectionEditor v-model="form.detail" type="culture" :id="editingId" />
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="showDialog = false">取消</button><button class="btn-submit" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : editingId ? '保存修改' : '发布文化' }}</button></div>
      </div>
    </div>

    <div v-if="detailTarget" class="modal-mask" @click.self="detailTarget = null">
      <div class="modal-content modal-lg"><div class="modal-header"><h3>文化详情 #{{ detailTarget.id }}</h3><button class="modal-close" @click="detailTarget = null">&times;</button></div>
        <div class="modal-body dialog-body">
          <div class="detail-hero">
            <img v-if="getImageUrl(detailTarget)" :src="getImageUrl(detailTarget)" class="detail-cover" />
            <div class="detail-hero-info">
              <div class="detail-name">{{ detailTarget.title }}</div>
              <div class="detail-meta">
                <span class="chip" v-if="detailTarget.category">{{ detailTarget.category }}</span>
                <span class="meta-item" v-if="detailTarget.era">🗓 {{ detailTarget.era }}</span>
                <span class="meta-item" v-if="detailTarget.region">📍 {{ detailTarget.region }}</span>
                <span class="status-chip" :class="{ alert: detailTarget.status === '濒危', ok: detailTarget.status === '活态传承' }">{{ detailTarget.status || '未标记' }}</span>
              </div>
            </div>
          </div>
          <div class="detail-tags" v-if="tagList(detailTarget).length"><span v-for="t in tagList(detailTarget)" :key="t" class="mini-tag">{{ t }}</span></div>
          <div class="detail-stats">
            <div class="dstat-item"><span class="dstat-num">{{ detailTarget.views || 0 }}</span><span class="dstat-label">浏览</span></div>
            <div class="dstat-item"><span class="dstat-num hot">{{ detailTarget.favoritesCount || 0 }}</span><span class="dstat-label">收藏</span></div>
            <div class="dstat-item"><span class="dstat-num">{{ detailTarget.experienceCount || 0 }}</span><span class="dstat-label">体验人次</span></div>
            <div class="dstat-item"><span class="dstat-num"><span class="star-icon">★</span> {{ detailTarget.rating?.toFixed?.(1) || '暂无' }}</span><span class="dstat-label">评分({{ detailTarget.reviewCount || 0 }}条)</span></div>
          </div>
          <div class="detail-images" v-if="imageList(detailTarget).length"><img v-for="(img, i) in imageList(detailTarget)" :key="i" :src="assetUrl(img)" class="detail-img" /></div>
          <div class="detail-block" v-if="inheritorList(detailTarget).length"><h4>传承人</h4><div><span v-for="p in inheritorList(detailTarget)" :key="p" class="mini-tag person">{{ p }}</span></div></div>
          <div class="detail-block" v-if="detailTarget.content"><h4>内容</h4><p class="detail-text">{{ detailTarget.content }}</p></div>
          <div class="detail-block" v-if="detailSections.length">
            <h4>详细介绍</h4>
            <div v-for="(s, i) in detailSections" :key="i" class="detail-section"><h5>{{ s.title }}</h5><p class="detail-text">{{ s.body }}</p></div>
          </div>
          <div class="detail-block" v-if="timelineList(detailTarget).length">
            <h4>发展时间线</h4>
            <div v-for="(t, i) in timelineList(detailTarget)" :key="i" class="timeline-item"><span class="tl-date">{{ t.time || t.year || t.date || '-' }}</span><span class="tl-desc">{{ t.description || t.text || t.event || '' }}</span></div>
          </div>
          <div class="detail-block" v-if="detailTarget.relatedSpots?.length"><h4>关联景点 ID</h4><div><span v-for="id in detailTarget.relatedSpots" :key="id" class="mini-tag">#{{ id }}</span></div></div>
          <div class="detail-block">
            <h4>基础信息</h4>
            <div class="kv-grid">
              <div class="kv-item"><span class="kv-label">创建时间</span><span class="kv-value">{{ formatTime(detailTarget.createdAt) }}</span></div>
              <div class="kv-item"><span class="kv-label">更新时间</span><span class="kv-value">{{ formatTime(detailTarget.updatedAt) }}</span></div>
            </div>
          </div>
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="detailTarget = null">关闭</button></div>
      </div>
    </div>

    <div v-if="deleteTarget" class="modal-mask" @click.self="deleteTarget = null">
      <div class="modal-content modal-sm"><div class="modal-header"><h3>确认删除</h3><button class="modal-close" @click="deleteTarget = null">&times;</button></div><div class="modal-body"><p class="audit-hint">确定删除「{{ deleteTarget.title }}」吗？</p></div><div class="modal-footer"><button class="btn-cancel" @click="deleteTarget = null">取消</button><button class="btn-submit danger" @click="doDelete">确认删除</button></div></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import request from '@tourist/api/request'
import { adminUploadImage } from '@tourist/api/upload'
import DetailSectionEditor from '../components/DetailSectionEditor.vue'
const cultures = ref([]); const total = ref(0); const pageNum = ref(1); const pageSize = 20; const loading = ref(false); const saving = ref(false); const batching = ref(false); const showDialog = ref(false); const editingId = ref(null); const keyword = ref(''); const deleteTarget = ref(null); const detailTarget = ref(null)
const filterCategory = ref(''); const filterEra = ref(''); const filterRegion = ref('')
const categoryOptions = ['非遗', '民俗', '历史故事', '传统技艺', '传统戏剧', '传统音乐', '传统舞蹈', '饮食文化', '茶文化', '建筑文化', '民间传说', '节庆活动']
const eraOptions = ['古代', '近代', '现代']
const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
const form = reactive({ title: '', category: '', region: '', era: '', status: '', tags: '', inheritors: '', relatedSpots: '', content: '', detail: '' }); const uploading = ref(false); const uploadedImages = ref([])
const detailSections = computed(() => {
  const t = detailTarget.value
  if (!t) return []
  if (Array.isArray(t.detail)) return t.detail
  if (typeof t.detail === 'string' && t.detail) {
    try { const arr = JSON.parse(t.detail); return Array.isArray(arr) ? arr : [] } catch { return [] }
  }
  return []
})
function assetUrl(url) { if (!url || typeof url !== 'string' || !url.startsWith('/')) return url; if (!/^\/(cultures|foods|images|icons)\//.test(url)) return url; if (url.startsWith(import.meta.env.BASE_URL)) return url; return import.meta.env.BASE_URL.replace(/\/$/, '') + url }
// 编辑时还原为原始存储路径，避免管理端 /admin 前缀写回数据库
function normalizeImageUrl(url) { if (!url || typeof url !== 'string') return url; const base = (import.meta.env.BASE_URL || '/').replace(/\/$/, ''); if (base && url.startsWith(base + '/')) return url.slice(base.length); return url }
function getImageUrl(row) { if (row.images && Array.isArray(row.images) && row.images.length) return assetUrl(row.images[0]); if (typeof row.images === 'string' && row.images) { try { const arr = JSON.parse(row.images); return arr?.length ? assetUrl(arr[0]) : null } catch { return null } } return null }
function imageList(row) { if (!row) return []; if (Array.isArray(row.images)) return row.images; if (typeof row.images === 'string' && row.images) { try { const arr = JSON.parse(row.images); return Array.isArray(arr) ? arr : [] } catch { return [] } } return [] }
function tagList(row) { if (!row) return []; if (Array.isArray(row.tags)) return row.tags; if (typeof row.tags === 'string' && row.tags) { try { const arr = JSON.parse(row.tags); return Array.isArray(arr) ? arr : [] } catch { return [] } } return [] }
function inheritorList(row) { if (!row) return []; if (Array.isArray(row.inheritors)) return row.inheritors; if (typeof row.inheritors === 'string' && row.inheritors) { try { const arr = JSON.parse(row.inheritors); return Array.isArray(arr) ? arr : [] } catch { return [] } } return [] }
function timelineList(row) { if (!row) return []; if (Array.isArray(row.timeline)) return row.timeline; if (typeof row.timeline === 'string' && row.timeline) { try { const arr = JSON.parse(row.timeline); return Array.isArray(arr) ? arr : [] } catch { return [] } } return [] }
function formatTime(str) { if (!str) return '-'; return String(str).replace('T', ' ').replace(/\.\d+$/, '').substring(0, 16) }
function toJsonArray(text) { if (!text || !text.trim()) return null; const items = text.split(/[,，、\s]+/).map(s => s.trim()).filter(Boolean); return items.length ? JSON.stringify(items) : null }
function textFromJson(value) {
  if (!value) return ''
  if (Array.isArray(value)) return value.join(',')
  if (typeof value === 'string') {
    const s = value.trim()
    if ((s.startsWith('[') && s.endsWith(']')) || (s.startsWith('{') && s.endsWith('}'))) { try { const arr = JSON.parse(s); return Array.isArray(arr) ? arr.join(',') : value } catch { return value } }
    return value
  }
  return String(value)
}
const search = () => { pageNum.value = 1; fetchCultures() }
const resetFilter = () => { keyword.value = ''; filterCategory.value = ''; filterEra.value = ''; filterRegion.value = ''; pageNum.value = 1; fetchCultures() }
async function fetchCultures() {
  loading.value = true
  try {
    const res = await request.get('/admin/cultures', { params: { pageNum: pageNum.value, pageSize, keyword: keyword.value || undefined, category: filterCategory.value || undefined, era: filterEra.value || undefined, region: filterRegion.value || undefined } })
    cultures.value = res.data?.rows || []; total.value = res.data?.total || 0
  } catch {} finally { loading.value = false }
}
async function batchGenerateDetail() {
  if (batching.value) return
  batching.value = true
  try {
    const res = await request.post('/admin/content/culture/generate-missing')
    alert(`已补全 ${res.data ?? 0} 条文化详细介绍`)
    fetchCultures()
  } catch (e) { alert(e?.response?.data?.message || e?.message || '补全失败，请稍后重试') }
  finally { batching.value = false }
}
function openDialog() { resetForm(); showDialog.value = true }
function resetForm() { editingId.value = null; Object.assign(form, { title: '', category: '', region: '', era: '', status: '', tags: '', inheritors: '', relatedSpots: '', content: '', detail: '' }); uploadedImages.value = [] }
function editItem(row) {
  editingId.value = row.id
  Object.assign(form, { title: row.title || '', category: row.category || '', region: row.region || '', era: row.era || '', status: row.status || '', tags: textFromJson(row.tags), inheritors: textFromJson(row.inheritors), relatedSpots: textFromJson(row.relatedSpots), content: row.content || '', detail: row.detail || '' })
  uploadedImages.value = imageList(row).map(normalizeImageUrl)
  showDialog.value = true
}
function openDetail(row) { detailTarget.value = row }
async function handleFileSelect(e) { const file = e.target.files?.[0]; if (!file) return; e.target.value = ''; if (!file.type.startsWith('image/')) return alert('只能上传图片'); if (file.size > 5*1024*1024) return alert('图片不超过5MB'); uploading.value = true; try { const res = await adminUploadImage(file, 'culture'); if (res.data?.url) uploadedImages.value.push(res.data.url) } catch { alert('上传失败') } finally { uploading.value = false } }
function removeImage(idx) { uploadedImages.value.splice(idx, 1) }
async function handleSave() {
  if (!form.title.trim()) return alert('请输入文化标题')
  saving.value = true
  try {
    const data = { ...form, tags: toJsonArray(form.tags), inheritors: toJsonArray(form.inheritors), relatedSpots: toJsonArray(form.relatedSpots), images: uploadedImages.value.length > 0 ? JSON.stringify(uploadedImages.value) : null }
    if (editingId.value) { await request.put('/admin/cultures/' + editingId.value, data) } else { await request.post('/admin/cultures', data) }
    showDialog.value = false; fetchCultures()
  } catch { alert('保存失败') } finally { saving.value = false }
}
function handleDelete(row) { deleteTarget.value = row }
async function doDelete() { if (!deleteTarget.value) return; try { await request.delete('/admin/cultures/' + deleteTarget.value.id); deleteTarget.value = null; fetchCultures() } catch { alert('删除失败') } }
onMounted(() => fetchCultures())
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
.culture-manage { --primary: #C8553D; --accent: #F28F3B; --font-display: 'DM Serif Display','Noto Serif SC',Georgia,serif; --font-body: 'Crimson Pro','Noto Serif SC',Georgia,serif; padding-bottom: 32px; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) both; }
.page-title { font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px; position: relative; display: inline-block; }
.page-title::after { content: ''; position: absolute; bottom: -4px; left: 0; width: 48px; height: 3px; border-radius: 2px; background: linear-gradient(90deg,var(--primary),var(--accent)); }
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }
.btn-add { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-add:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.header-right { display: flex; align-items: center; gap: 12px; }
.btn-ai-batch {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 10px 18px; border-radius: 10px;
  border: 1px solid rgba(200,85,61,.32);
  background: linear-gradient(135deg, rgba(200,85,61,.10), rgba(242,143,59,.06));
  color: var(--primary); font-family: var(--font-body); font-size: 14px; font-weight: 600;
  cursor: pointer; transition: all .2s ease;
}
.btn-ai-batch:hover { border-color: var(--primary); background: rgba(200,85,61,.16); box-shadow: 0 4px 14px rgba(200,85,61,.12); transform: translateY(-1px); }
.btn-ai-batch:disabled { opacity: .6; cursor: wait; transform: none; box-shadow: none; }
.ai-spark { font-size: 15px; line-height: 1; }
.filter-bar { display: flex; gap: 12px; margin-bottom: 20px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.1s both; }
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; background: #fff; border: 1px solid rgba(0,0,0,0.08); border-radius: 10px; padding: 10px 14px; }
.search-box:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.search-box svg { color: #8A8580; flex-shrink: 0; }
.search-box input { flex: 1; border: none; outline: none; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: transparent; }
.filter-select, .filter-input { padding: 10px 14px; border: 1px solid rgba(0,0,0,0.08); border-radius: 10px; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: #fff; outline: none; }
.filter-select { min-width: 110px; cursor: pointer; }
.filter-input { width: 100px; }
.filter-select:focus, .filter-input:focus { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.btn-search { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-search:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.btn-reset { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; color: #6B6560; cursor: pointer; }
.btn-reset:hover { border-color: var(--primary); color: var(--primary); }
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 1150px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; white-space: nowrap; }
.data-table td { padding: 12px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; }
.cell-time { color: #8A8580; font-size: 13px; white-space: nowrap; }
.item-name { font-weight: 600; }
.thumb-img { width: 48px; height: 48px; border-radius: 6px; object-fit: cover; }
.text-muted { color: #A8A29E; }
.chip { display: inline-block; padding: 3px 10px; border-radius: 100px; font-size: 12px; font-weight: 600; color: #C8553D; background: rgba(200,85,61,.08); border: 1px solid rgba(200,85,61,.18); white-space: nowrap; }
.tags-cell { display: flex; flex-wrap: wrap; gap: 4px; }
.mini-tag { display: inline-block; padding: 2px 8px; border-radius: 100px; font-size: 11px; font-weight: 500; color: #6B6560; background: rgba(107,101,96,.08); border: 1px solid rgba(107,101,96,.14); white-space: nowrap; }
.mini-tag.person { color: #B9472F; background: rgba(200,85,61,.06); border-color: rgba(200,85,61,.16); }
.era-badge { display: inline-block; padding: 3px 10px; border-radius: 100px; font-size: 12px; font-weight: 600; color: #3D6BC8; background: rgba(61,107,200,.08); border: 1px solid rgba(61,107,200,.18); white-space: nowrap; }
.stat-th { display: flex; align-items: center; gap: 8px; }
.stat-th .stat-label { font-weight: 400; }
.stat-th b { color: #E3E0DC; font-weight: 400; }
.stat-cell { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.stat-num { font-weight: 600; color: #4A4540; }
.stat-num.hot { color: var(--primary); }
.stat-divider { color: #E3E0DC; }
.rating-badge { display: inline-flex; align-items: center; gap: 3px; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 6px; }
.star-icon { color: #F28F3B; }
.empty-row { text-align: center; padding: 48px; color: #8A8580; }
.action-btns { display: flex; gap: 6px; }
.action-btn { padding: 5px 10px; border-radius: 6px; font-family: var(--font-body); font-size: 12px; border: 1px solid rgba(0,0,0,0.08); background: #fff; cursor: pointer; transition: all 0.2s; }
.action-btn:hover { border-color: var(--primary); color: var(--primary); }
.action-btn.edit:hover { background: rgba(200,85,61,.10); border-color: var(--primary); color: var(--primary); }
.action-btn.del { color: #C8553D; border-color: rgba(200,85,61,0.2); }
.action-btn.del:hover { background: #C8553D; color: #fff; }
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; }
.pagination button { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.pagination button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.pagination button:disabled { opacity: 0.4; cursor: not-allowed; }
.page-info { font-family: var(--font-body); font-size: 14px; color: #8A8580; }
.modal-mask { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: #fff; border-radius: 16px; width: 500px; max-width: 95vw; max-height: 90vh; overflow-y: auto; box-shadow: 0 24px 80px rgba(26,22,20,0.18); }
.modal-sm { width: 400px; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 22px 24px 0; }
.modal-header h3 { font-family: var(--font-display); font-size: 20px; color: #1A1614; margin: 0; }
.modal-close { width: 32px; height: 32px; border: none; background: none; font-size: 22px; color: #8A8580; cursor: pointer; }
.modal-body { padding: 20px 24px; }
.dialog-body { max-height: 60vh; overflow-y: auto; }
.modal-footer { display: flex; justify-content: flex-end; gap: 12px; padding: 0 24px 22px; }
.form-group { margin-bottom: 18px; }
.form-group label { display: block; margin-bottom: 6px; font-family: var(--font-body); font-size: 13px; font-weight: 500; color: #4A4540; }
.required { color: #ff6b6b; }
.form-row { display: flex; gap: 12px; }
.form-group input, .form-group textarea { width: 100%; padding: 10px 12px; border: 1px solid rgba(0,0,0,0.12); border-radius: 8px; font-family: var(--font-body); font-size: 14px; outline: none; box-sizing: border-box; }
.form-group input:focus, .form-group textarea:focus { border-color: var(--primary); }
.form-group textarea { resize: vertical; }
.image-upload-area { display: flex; flex-wrap: wrap; gap: 8px; }
.image-preview { position: relative; width: 72px; height: 72px; border-radius: 8px; overflow: hidden; border: 1px solid rgba(0,0,0,0.06); }
.image-preview img { width: 100%; height: 100%; object-fit: cover; }
.remove-img-btn { position: absolute; top: 2px; right: 2px; width: 20px; height: 20px; border: none; background: rgba(0,0,0,0.6); color: #fff; border-radius: 50%; font-size: 14px; cursor: pointer; display: flex; align-items: center; justify-content: center; }
.upload-btn { width: 72px; height: 72px; border: 2px dashed #ddd; border-radius: 8px; display: flex; align-items: center; justify-content: center; cursor: pointer; }
.upload-btn:hover { border-color: var(--primary); }
.upload-btn span { font-size: 28px; color: #ccc; }
.upload-hint { display: block; margin-top: 8px; font-size: 12px; color: #999; }
.btn-cancel { padding: 10px 22px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }
.btn-submit.danger { background: #E63946; }
.btn-submit.danger:hover { background: #c62828; }
.audit-hint { font-family: var(--font-body); font-size: 14px; color: #4A4540; margin-bottom: 12px; }
.detail-hero { display: flex; gap: 16px; align-items: center; margin-bottom: 16px; }
.detail-cover { width: 96px; height: 96px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.detail-name { font-family: var(--font-display); font-size: 22px; color: #1A1614; margin-bottom: 8px; }
.detail-meta { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; font-family: var(--font-body); font-size: 13px; color: #6B6560; }
.meta-item { display: inline-flex; align-items: center; gap: 3px; }
.status-chip { display: inline-block; padding: 3px 10px; border-radius: 100px; font-size: 12px; font-weight: 600; color: #6B6560; background: rgba(107,101,96,.08); border: 1px solid rgba(107,101,96,.16); }
.status-chip.alert { color: #E63946; background: rgba(230,57,70,.08); border-color: rgba(230,57,70,.2); }
.status-chip.ok { color: #2F9E6E; background: rgba(47,158,110,.08); border-color: rgba(47,158,110,.2); }
.detail-tags { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 14px; }
.detail-stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 16px; }
.dstat-item { display: flex; flex-direction: column; align-items: center; gap: 2px; background: #FAF9F7; border: 1px solid rgba(0,0,0,0.05); border-radius: 12px; padding: 12px 8px; }
.dstat-num { font-size: 18px; font-weight: 700; color: #1A1614; }
.dstat-num.hot { color: var(--primary); }
.dstat-label { font-size: 11px; color: #8A8580; }
.detail-images { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 16px; }
.detail-img { width: 140px; height: 100px; border-radius: 10px; object-fit: cover; border: 1px solid rgba(0,0,0,0.05); }
.detail-block { margin-bottom: 18px; }
.detail-block h4 { font-family: var(--font-body); font-size: 13px; font-weight: 700; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; margin: 0 0 8px; }
.detail-text { font-family: var(--font-body); font-size: 14px; line-height: 1.8; color: #4A4540; margin: 0; white-space: pre-wrap; }
.detail-section { margin-bottom: 12px; }
.detail-section h5 { font-size: 14px; font-weight: 600; color: #1A1614; margin: 0 0 4px; }
.timeline-item { display: flex; gap: 10px; align-items: baseline; padding: 6px 0; border-bottom: 1px dashed rgba(0,0,0,0.06); font-size: 13px; }
.tl-date { font-weight: 600; color: var(--primary); white-space: nowrap; min-width: 70px; }
.tl-desc { color: #4A4540; }
.kv-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; }
.kv-item { display: flex; flex-direction: column; gap: 4px; background: #FAF9F7; border: 1px solid rgba(0,0,0,0.04); border-radius: 10px; padding: 10px 14px; }
.kv-label { font-size: 12px; color: #8A8580; }
.kv-value { font-family: var(--font-body); font-size: 14px; color: #1A1614; }
.hide-sm { display: table-cell; }
@media (max-width: 768px) { .page-title { font-size: 24px; } .form-row { flex-direction: column; gap: 0; } .modal-content { width: 95vw; } .hide-sm { display: none; } .filter-select { min-width: auto; } .detail-stats { grid-template-columns: repeat(2, 1fr); } }
</style>