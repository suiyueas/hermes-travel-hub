<template>
  <div class="food-manage">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">美食管理</h2>
        <span class="page-subtitle">共 {{ total }} 条美食</span>
      </div>
      <div class="header-right">
        <button class="btn-ai-batch" :disabled="batching" @click="batchGenerateDetail"><span class="ai-spark">✦</span>{{ batching ? '补全中...' : 'AI 补全介绍' }}</button>
        <button class="btn-add" @click="openDialog()">+ 新增美食</button>
      </div>
    </div>

    <div class="filter-bar">
      <div class="search-box">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="keyword" placeholder="搜索美食名称或城市..." @keyup.enter="search" />
      </div>
      <button class="btn-search" @click="search">搜索</button>
    </div>

    <div class="table-wrapper">
      <table class="data-table">
        <thead>
          <tr><th style="width:60px">ID</th><th style="width:80px">图片</th><th style="width:140px">名称</th><th style="width:80px">城市</th><th>简介</th><th style="width:80px">评分</th><th style="width:120px">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in foods" :key="row.id">
            <td class="cell-id">#{{ row.id }}</td>
            <td><img v-if="getImageUrl(row)" :src="getImageUrl(row)" class="thumb-img" /><span v-else class="text-muted">-</span></td>
            <td><span class="item-name">{{ row.name }}</span></td><td>{{ row.city || '-' }}</td>
            <td><div class="summary-cell">{{ row.summary || '-' }}</div></td>
            <td><span class="rating-badge" v-if="row.rating"><span class="star-icon">★</span> {{ row.rating?.toFixed?.(1) || row.rating }}</span><span v-else class="text-muted">-</span></td>
            <td><div class="action-btns"><button class="action-btn edit" @click="editItem(row)">编辑</button><button class="action-btn del" @click="handleDelete(row)">删除</button></div></td>
          </tr>
          <tr v-if="!loading && foods.length === 0"><td colspan="7" class="empty-row">暂无美食数据</td></tr>
        </tbody>
      </table>
    </div>

    <div class="pagination" v-if="total > pageSize">
      <button :disabled="pageNum <= 1" @click="pageNum--; fetchFoods()">上一页</button>
      <span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span>
      <button :disabled="pageNum >= totalPages" @click="pageNum++; fetchFoods()">下一页</button>
    </div>

    <div v-if="showDialog" class="modal-mask" @click.self="showDialog = false">
      <div class="modal-content modal-lg"><div class="modal-header"><h3>{{ editingId ? '编辑美食' : '新增美食' }}</h3><button class="modal-close" @click="showDialog = false">&times;</button></div>
        <div class="modal-body dialog-body">
          <div class="form-group"><label>名称 <span class="required">*</span></label><input v-model="form.name" placeholder="美食名称" maxlength="50" /></div>
          <div class="form-group"><label>城市</label><input v-model="form.city" placeholder="如：杭州" /></div>
          <div class="form-group"><label>图片上传</label><div class="image-upload-area"><div v-for="(img, idx) in uploadedImages" :key="idx" class="image-preview"><img :src="img" /><button class="remove-img-btn" @click="removeImage(idx)">×</button></div><label v-if="uploadedImages.length < 5" class="upload-btn"><input type="file" accept="image/*" hidden @change="handleFileSelect" /><span>+</span></label></div><span v-if="uploading" class="upload-hint">上传中...</span></div>
          <div class="form-group"><label>简介</label><textarea v-model="form.summary" rows="3" placeholder="美食简介..." maxlength="500"></textarea></div>
          <DetailSectionEditor v-model="form.detail" type="food" :id="editingId" />
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="showDialog = false">取消</button><button class="btn-submit" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : editingId ? '保存修改' : '发布美食' }}</button></div>
      </div>
    </div>

    <div v-if="deleteTarget" class="modal-mask" @click.self="deleteTarget = null">
      <div class="modal-content modal-sm"><div class="modal-header"><h3>确认删除</h3><button class="modal-close" @click="deleteTarget = null">&times;</button></div><div class="modal-body"><p class="audit-hint">确定删除「{{ deleteTarget.name }}」吗？</p></div><div class="modal-footer"><button class="btn-cancel" @click="deleteTarget = null">取消</button><button class="btn-submit danger" @click="doDelete">确认删除</button></div></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import request from '@tourist/api/request'
import DetailSectionEditor from '../components/DetailSectionEditor.vue'
const foods = ref([]); const total = ref(0); const pageNum = ref(1); const pageSize = 20; const loading = ref(false)
const saving = ref(false); const batching = ref(false); const showDialog = ref(false); const editingId = ref(null); const keyword = ref(''); const deleteTarget = ref(null)
const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
const form = reactive({ name: '', city: '', summary: '', detail: '' })
const uploading = ref(false); const uploadedImages = ref([])

function assetUrl(url) {
  if (!url || typeof url !== 'string' || !url.startsWith('/')) return url
  if (!/^\/(cultures|foods|images|icons)\//.test(url)) return url
  if (url.startsWith(import.meta.env.BASE_URL)) return url
  return import.meta.env.BASE_URL.replace(/\/$/, '') + url
}
// 编辑时还原为原始存储路径，避免管理端 /admin 前缀写回数据库
function normalizeImageUrl(url) {
  if (!url || typeof url !== 'string') return url
  const base = (import.meta.env.BASE_URL || '/').replace(/\/$/, '')
  if (base && url.startsWith(base + '/')) return url.slice(base.length)
  return url
}
function getImageUrl(row) {
  if (row.images && Array.isArray(row.images) && row.images.length) return assetUrl(row.images[0])
  if (typeof row.images === 'string' && row.images) { try { const arr = JSON.parse(row.images); return arr?.length ? assetUrl(arr[0]) : null } catch { return null } }
  return null
}
const search = () => { pageNum.value = 1; fetchFoods() }
async function fetchFoods() { loading.value = true; try { const res = await request.get('/admin/foods', { params: { pageNum: pageNum.value, pageSize, keyword: keyword.value || undefined } }); foods.value = res.data?.rows || []; total.value = res.data?.total || 0 } catch {} finally { loading.value = false } }
async function batchGenerateDetail() {
  if (batching.value) return
  batching.value = true
  try {
    const res = await request.post('/admin/content/food/generate-missing')
    alert(`已补全 ${res.data ?? 0} 条美食详细介绍`)
    fetchFoods()
  } catch (e) { alert(e?.response?.data?.message || e?.message || '补全失败，请稍后重试') }
  finally { batching.value = false }
}
function openDialog() { resetForm(); showDialog.value = true }
function resetForm() { editingId.value = null; Object.assign(form, { name: '', city: '', summary: '', detail: '' }); uploadedImages.value = [] }
function editItem(row) { editingId.value = row.id; Object.assign(form, { name: row.name || '', city: row.city || '', summary: row.summary || '', detail: row.detail || '' }); uploadedImages.value = Array.isArray(row.images) ? row.images.map(normalizeImageUrl) : typeof row.images === 'string' ? (() => { try { return JSON.parse(row.images).map(normalizeImageUrl) } catch { return [] } })() : []; showDialog.value = true }
async function handleFileSelect(e) { const file = e.target.files?.[0]; if (!file) return; e.target.value = ''; if (!file.type.startsWith('image/')) return alert('只能上传图片'); if (file.size > 5*1024*1024) return alert('图片不超过5MB'); uploading.value = true; try { const fd = new FormData(); fd.append('file', file); const res = await request.post('/upload/image', fd, { headers: { 'Content-Type': 'multipart/form-data' } }); if (res.data?.url) uploadedImages.value.push(res.data.url) } catch { alert('上传失败') } finally { uploading.value = false } }
function removeImage(idx) { uploadedImages.value.splice(idx, 1) }
async function handleSave() { if (!form.name.trim()) return alert('请输入美食名称'); saving.value = true; try { const data = { ...form, images: uploadedImages.value.length > 0 ? JSON.stringify(uploadedImages.value) : null }; if (editingId.value) { await request.put('/admin/foods/' + editingId.value, data) } else { await request.post('/admin/foods', data) }; showDialog.value = false; fetchFoods() } catch { alert('保存失败') } finally { saving.value = false } }
function handleDelete(row) { deleteTarget.value = row }
async function doDelete() { if (!deleteTarget.value) return; try { await request.delete('/admin/foods/' + deleteTarget.value.id); deleteTarget.value = null; fetchFoods() } catch { alert('删除失败') } }
onMounted(() => fetchFoods())
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
.food-manage { --primary: #C8553D; --accent: #F28F3B; --font-display: 'DM Serif Display','Noto Serif SC',Georgia,serif; --font-body: 'Crimson Pro','Noto Serif SC',Georgia,serif; padding-bottom: 32px; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) both; }
.page-title { font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px; position: relative; display: inline-block; }
.page-title::after { content: ''; position: absolute; bottom: -4px; left: 0; width: 48px; height: 3px; border-radius: 2px; background: linear-gradient(90deg,var(--primary),var(--accent)); }
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }
.btn-add { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; transition: background 0.2s; }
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
.btn-search { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-search:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 700px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; }
.data-table td { padding: 14px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; }
.item-name { font-weight: 600; }
.thumb-img { width: 48px; height: 48px; border-radius: 6px; object-fit: cover; }
.text-muted { color: #A8A29E; }
.summary-cell { max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rating-badge { display: inline-flex; align-items: center; gap: 3px; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 6px; }
.star-icon { color: #F28F3B; }
.empty-row { text-align: center; padding: 48px; color: #8A8580; }
.action-btns { display: flex; gap: 6px; }
.action-btn { padding: 5px 10px; border-radius: 6px; font-family: var(--font-body); font-size: 12px; border: 1px solid rgba(0,0,0,0.08); background: #fff; cursor: pointer; transition: all 0.2s; }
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
@media (max-width: 768px) { .page-title { font-size: 24px; } .modal-content { width: 95vw; } }
</style>
