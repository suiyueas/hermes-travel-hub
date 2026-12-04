<template>
  <div class="tlog-form-page">
    <!-- ═══ 返回按钮 ═══ -->
    <button class="back-btn" @click="router.push('/travelogues')">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/>
      </svg>
      返回游记广场
    </button>

    <!-- ═══ 页面标题 ═══ -->
    <header class="form-head">
      <h1 class="form-title">{{ isEdit ? t('page.editTravelogue') : t('page.newTravelogue') }}</h1>
      <p class="form-desc">{{ isEdit ? '修改你的旅行故事' : '记录你的旅行故事' }}</p>
    </header>

    <!-- ═══ 表单内容 ═══ -->
    <div class="form-body" v-loading="loading">
      <!-- 标题 -->
      <div class="form-field">
        <label class="field-label">游记标题</label>
        <input
          v-model="form.title"
          type="text"
          class="field-input title-input"
          placeholder="给你的游记起个标题..."
          maxlength="200"
        />
        <span class="field-count">{{ form.title.length }}/200</span>
        <label class="ai-assist-toggle">
          <input type="checkbox" v-model="aiAssisted" />
          <span class="ai-assist-badge">✨ AI 辅助写作</span>
        </label>
      </div>

      <!-- 写作风格 -->
      <div class="form-field">
        <label class="field-label">写作风格</label>
        <div class="style-options">
          <button
            v-for="s in styles"
            :key="s.value"
            class="style-btn"
            :class="{ active: form.style === s.value }"
            @click="form.style = form.style === s.value ? '' : s.value"
          >
            <span class="style-icon">{{ s.icon }}</span>
            <span class="style-name">{{ s.label }}</span>
            <span class="style-desc">{{ s.desc }}</span>
          </button>
        </div>
      </div>

      <!-- 富文本编辑器 -->
      <div class="form-field">
        <label class="field-label">游记内容</label>
        <div class="editor-wrap">
          <!-- 格式工具栏 -->
          <div class="editor-toolbar">
            <button
              v-for="btn in toolbarButtons"
              :key="btn.cmd"
              class="toolbar-btn"
              :title="btn.title"
              @click="execFormat(btn.cmd, btn.value)"
            >
              <span v-html="btn.icon"></span>
            </button>
          </div>
          <!-- 编辑区域 -->
          <div
            ref="editorRef"
            class="editor-content"
            contenteditable="true"
            :data-placeholder="'开始写下你的旅行故事...\n\n可以使用工具栏格式化文本，也可以直接输入纯文字。'"
            @input="onEditorInput"
            @paste="onPaste"
          ></div>
        </div>
      </div>

      <!-- 图片上传（简易版） -->
      <div class="form-field">
        <label class="field-label">封面图片 <span class="field-optional">（可选）</span></label>
        <div class="image-upload">
          <div v-if="form.images.length > 0" class="image-preview-list">
            <div v-for="(img, idx) in form.images" :key="idx" class="image-preview">
              <img :src="img" alt="封面" />
              <button class="img-remove" @click="removeImage(idx)">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                  <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>
          </div>
          <label class="upload-btn" v-if="form.images.length < 3">
            <input type="file" accept="image/*" @change="handleImageUpload" hidden />
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/>
            </svg>
            <span>添加图片</span>
          </label>
        </div>
        <p class="field-hint">最多上传 3 张图片，第一张将作为封面展示</p>
      </div>

      <!-- 目的地 -->
      <div class="form-field">
        <label class="field-label">目的地 <span class="field-optional">（可选）</span></label>
        <input
          v-model="form.destination"
          type="text"
          class="field-input"
          placeholder="例如：北京、上海、杭州..."
        />
      </div>

      <!-- 行程信息 -->
      <div class="form-field">
        <label class="field-label">行程信息 <span class="field-optional">（可选）</span></label>
        <div class="trip-info-grid">
          <div class="trip-info-item">
            <span class="trip-info-label">行程天数</span>
            <input
              v-model.number="form.tripDays"
              type="number"
              class="field-input"
              placeholder="天数"
              min="1"
              max="30"
            />
          </div>
          <div class="trip-info-item">
            <span class="trip-info-label">人均花费 (元)</span>
            <input
              v-model.number="form.avgCost"
              type="number"
              class="field-input"
              placeholder="费用"
              min="0"
            />
          </div>
          <div class="trip-info-item">
            <span class="trip-info-label">出行季节</span>
            <select v-model="form.travelSeason" class="field-input">
              <option value="">请选择</option>
              <option value="春季">春季</option>
              <option value="夏季">夏季</option>
              <option value="秋季">秋季</option>
              <option value="冬季">冬季</option>
            </select>
          </div>
        </div>
      </div>

      <!-- 游玩方式 -->
      <div class="form-field">
        <label class="field-label">游玩方式 <span class="field-optional">（可选）</span></label>
        <div class="travel-style-options">
          <button
            v-for="ts in travelStyles"
            :key="ts"
            class="style-btn"
            :class="{ active: form.travelStyle.includes(ts) }"
            @click="toggleTravelStyle(ts)"
          >
            {{ ts }}
          </button>
        </div>
      </div>

      <!-- 标签 -->
      <div class="form-field">
        <label class="field-label">标签 <span class="field-optional">（可选）</span></label>
        <div class="tags-input-wrap">
          <div class="tags-list">
            <span v-for="(tag, idx) in form.tags" :key="idx" class="tag-item">
              # {{ tag }}
              <button class="tag-remove" @click="removeTag(idx)">×</button>
            </span>
          </div>
          <input
            v-model="newTag"
            type="text"
            class="field-input"
            placeholder="输入标签后按回车添加"
            @keydown.enter.prevent="addTag"
          />
        </div>
      </div>
    </div>

    <!-- ═══ 底部操作栏 ═══ -->
    <footer class="form-footer">
      <div class="footer-left">
        <span class="word-count">{{ wordCount }} 字</span>
      </div>
      <div class="footer-right">
        <button class="btn-draft" @click="saveDraft" :disabled="saving">
          {{ saving && form.status === 'DRAFT' ? '保存中...' : '保存草稿' }}
        </button>
        <button class="btn-publish" @click="submitForReview" :disabled="saving">
          {{ saving && form.status === 'PENDING' ? '提交中...' : '提交审核' }}
        </button>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createTravelogue, getTravelogueDetail, updateTravelogue } from '@tourist/api/travelogue'
import { uploadImage } from '@tourist/api/upload'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isEdit = computed(() => !!route.params.id)
const loading = ref(false)
const saving = ref(false)
const editorRef = ref(null)
const aiAssisted = ref(false)

const form = reactive({
  title: '',
  content: '',
  style: '',
  images: [],
  status: 'DRAFT',
  destination: '',
  tripDays: null,
  avgCost: null,
  travelSeason: '',
  travelStyle: [],
  tags: [],
  relatedSpotIds: [],
  relatedFoodIds: [],
  relatedCultureIds: []
})

const styles = [
  { value: '文艺', label: '文艺', icon: '✍️', desc: '细腻感性的文字' },
  { value: '幽默', label: '幽默', icon: '😄', desc: '轻松有趣的叙述' },
  { value: '攻略', label: '攻略', icon: '📋', desc: '实用详细的指南' }
]

const travelStyles = ['自由行', '跟团游', '自驾游', '骑行', '徒步', '亲子游', '情侣游', '独自旅行']
const newTag = ref('')

const toolbarButtons = [
  { cmd: 'bold', title: '加粗', icon: '<b>B</b>' },
  { cmd: 'italic', title: '斜体', icon: '<i>I</i>' },
  { cmd: 'underline', title: '下划线', icon: '<u>U</u>' },
  { cmd: 'formatBlock', title: '标题', icon: 'H', value: 'H2' },
  { cmd: 'formatBlock', title: '引用', icon: '❝', value: 'BLOCKQUOTE' },
  { cmd: 'insertUnorderedList', title: '无序列表', icon: '•' },
  { cmd: 'insertOrderedList', title: '有序列表', icon: '1.' },
  { cmd: 'removeFormat', title: '清除格式', icon: '✕' }
]

const wordCount = computed(() => {
  const text = form.content.replace(/<[^>]*>/g, '').replace(/\s+/g, '')
  return text.length
})

function execFormat(cmd, value) {
  document.execCommand(cmd, false, value || null)
  editorRef.value?.focus()
}

function onEditorInput() {
  form.content = editorRef.value?.innerHTML || ''
}

function onPaste(e) {
  // 粘贴时只保留纯文本
  e.preventDefault()
  const text = e.clipboardData.getData('text/plain')
  document.execCommand('insertText', false, text)
}

function removeImage(idx) {
  form.images.splice(idx, 1)
}

function toggleTravelStyle(style) {
  const idx = form.travelStyle.indexOf(style)
  if (idx >= 0) {
    form.travelStyle.splice(idx, 1)
  } else {
    form.travelStyle.push(style)
  }
}

function addTag() {
  const tag = newTag.value.trim()
  if (tag && !form.tags.includes(tag)) {
    form.tags.push(tag)
    newTag.value = ''
  }
}

function removeTag(idx) {
  form.tags.splice(idx, 1)
}

async function handleImageUpload(e) {
  const file = e.target.files[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return
  }
  // 统一走上传接口，数据库中只保存返回的文件 URL，不再写入 base64
  try {
    const res = await uploadImage(file, 'travelogue')
    if (res.data?.url) {
      form.images.push(res.data.url)
      ElMessage.success('图片上传成功')
    }
  } catch (err) {
    ElMessage.error(err?.message || '图片上传失败')
  } finally {
    e.target.value = ''
  }
}

function validate() {
  if (!form.title.trim()) {
    ElMessage.warning('请输入游记标题')
    return false
  }
  const text = form.content.replace(/<[^>]*>/g, '').trim()
  if (!text) {
    ElMessage.warning('请输入游记内容')
    return false
  }
  return true
}

async function saveDraft() {
  if (!validate()) return
  form.status = 'DRAFT'
  await doSave()
}

async function submitForReview() {
  if (!validate()) return
  form.status = 'PENDING'
  await doSave()
}

async function doSave() {
  saving.value = true
  try {
    const data = {
      title: form.title.trim(),
      content: form.content,
      style: form.style,
      images: JSON.stringify(form.images),
      status: form.status,
      destination: form.destination,
      tripDays: form.tripDays,
      avgCost: form.avgCost,
      travelSeason: form.travelSeason,
      travelStyle: JSON.stringify(form.travelStyle),
      tags: JSON.stringify(form.tags),
      relatedSpotIds: JSON.stringify(form.relatedSpotIds),
      relatedFoodIds: JSON.stringify(form.relatedFoodIds),
      relatedCultureIds: JSON.stringify(form.relatedCultureIds),
      isAiGenerated: aiAssisted.value
    }

    if (isEdit.value) {
      await updateTravelogue(route.params.id, data)
      ElMessage.success(form.status === 'PENDING' ? '已提交审核，请等待管理员审核' : '草稿已保存')
      router.push(form.status === 'PENDING' ? '/my-travelogues?tab=PENDING' : '/my-travelogues')
    } else {
      const res = await createTravelogue(data)
      ElMessage.success(form.status === 'PENDING' ? '已提交审核，请等待管理员审核' : '草稿已保存')
      router.push(form.status === 'PENDING' ? '/my-travelogues?tab=PENDING' : '/my-travelogues')
    }
  } catch (e) {
    ElMessage.error('保存失败，请重试')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  if (isEdit.value) {
    loading.value = true
    try {
      const res = await getTravelogueDetail(route.params.id)
      const data = res.data
      form.title = data.title || ''
      form.content = data.content || ''
      form.style = data.style || ''
      form.images = data.images || []
      form.status = data.status || 'DRAFT'
      form.destination = data.destination || ''
      form.tripDays = data.tripDays || null
      form.avgCost = data.avgCost || null
      form.travelSeason = data.travelSeason || ''
      form.travelStyle = data.travelStyle || []
      form.tags = data.tags || []
      form.relatedSpotIds = data.relatedSpotIds || []
      form.relatedFoodIds = data.relatedFoodIds || []
      form.relatedCultureIds = data.relatedCultureIds || []
      await nextTick()
      if (editorRef.value) {
        editorRef.value.innerHTML = form.content
      }
    } catch (e) {
      ElMessage.error('加载游记失败')
      router.push('/travelogues')
    } finally {
      loading.value = false
    }
  }
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,300;0,9..144,500;0,9..144,700;1,9..144,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 */
/* ═══════════════════════════════════════════════════ */
.tlog-form-page {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #D4856A;
  --c-accent2: #E8A87C;
  --c-green: #5A8F6A;
  --c-border: rgba(13, 11, 9, 0.06);

  --font-display: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  max-width: 760px;
  margin: 0 auto;
  padding: 0 24px 120px;
}

/* ═══════════════════════════════════════════════════ */
/* 返回按钮 */
/* ═══════════════════════════════════════════════════ */
.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  padding: 24px 0;
  transition: color 0.2s;
}

.back-btn:hover {
  color: var(--c-text);
}

/* ═══════════════════════════════════════════════════ */
/* 页头 */
/* ═══════════════════════════════════════════════════ */
.form-head {
  margin-bottom: 36px;
  animation: headIn 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes headIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.form-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 36px);
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 6px;
  line-height: 1.25;
}

.form-desc {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 300;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 表单主体 */
/* ═══════════════════════════════════════════════════ */
.form-body {
  animation: bodyIn 0.7s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: 0.1s;
}

@keyframes bodyIn {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

.form-field {
  margin-bottom: 28px;
}

.field-label {
  display: block;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text2);
  margin-bottom: 10px;
  letter-spacing: 0.02em;
}

.field-optional {
  font-weight: 400;
  color: var(--c-text3);
}

.field-input {
  width: 100%;
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text);
  background: var(--c-surface);
  border: 1.5px solid rgba(13, 11, 9, 0.1);
  border-radius: 14px;
  padding: 14px 18px;
  transition: border-color 0.25s, box-shadow 0.25s;
  box-sizing: border-box;
}

.field-input:focus {
  outline: none;
  border-color: var(--c-accent);
  box-shadow: 0 0 0 3px rgba(212, 133, 106, 0.1);
}

.field-input::placeholder {
  color: var(--c-text3);
}

.title-input {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  padding: 16px 18px;
}

.field-count {
  display: block;
  text-align: right;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  margin-top: 6px;
}

.ai-assist-toggle { display: inline-flex; align-items: center; gap: 6px; cursor: pointer; margin-top: 8px; }
.ai-assist-toggle input { cursor: pointer; }
.ai-assist-badge { padding: 4px 10px; border-radius: 100px; background: rgba(123,104,238,.1); color: #7B68EE; font-size: 12px; }

.field-hint {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  margin-top: 8px;
}

/* ═══════════════════════════════════════════════════ */
/* 风格选择 */
/* ═══════════════════════════════════════════════════ */
.style-options {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.style-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 18px 12px;
  background: var(--c-surface);
  border: 1.5px solid rgba(13, 11, 9, 0.1);
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.25s;
}

.style-btn:hover {
  border-color: rgba(212, 133, 106, 0.3);
}

.style-btn.active {
  border-color: var(--c-accent);
  background: rgba(212, 133, 106, 0.04);
}

.style-icon {
  font-size: 24px;
  margin-bottom: 2px;
}

.style-name {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
}

.style-desc {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 富文本编辑器 */
/* ═══════════════════════════════════════════════════ */
.editor-wrap {
  background: var(--c-surface);
  border: 1.5px solid rgba(13, 11, 9, 0.1);
  border-radius: 14px;
  overflow: hidden;
  transition: border-color 0.25s, box-shadow 0.25s;
}

.editor-wrap:focus-within {
  border-color: var(--c-accent);
  box-shadow: 0 0 0 3px rgba(212, 133, 106, 0.1);
}

.editor-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  padding: 8px 12px;
  border-bottom: 1px solid rgba(13, 11, 9, 0.06);
  background: rgba(13, 11, 9, 0.015);
}

.toolbar-btn {
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 8px;
  background: none;
  color: var(--c-text2);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.toolbar-btn:hover {
  background: rgba(13, 11, 9, 0.06);
  color: var(--c-text);
}

.editor-content {
  min-height: 400px;
  padding: 20px 24px;
  font-family: 'Noto Serif SC', Georgia, serif;
  font-size: 16px;
  line-height: 2;
  color: var(--c-text2);
  outline: none;
}

.editor-content:empty::before {
  content: attr(data-placeholder);
  color: var(--c-text3);
  white-space: pre-line;
  pointer-events: none;
}

.editor-content :deep(h2) {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--c-text);
  margin: 24px 0 12px;
}

.editor-content :deep(blockquote) {
  border-left: 3px solid var(--c-accent);
  padding: 8px 16px;
  margin: 16px 0;
  background: rgba(212, 133, 106, 0.04);
  border-radius: 0 8px 8px 0;
  font-style: italic;
}

.editor-content :deep(ul),
.editor-content :deep(ol) {
  padding-left: 24px;
  margin: 8px 0;
}

/* ═══════════════════════════════════════════════════ */
/* 图片上传 */
/* ═══════════════════════════════════════════════════ */
.image-upload {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: flex-start;
}

.image-preview-list {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.image-preview {
  position: relative;
  width: 120px;
  height: 90px;
  border-radius: 12px;
  overflow: hidden;
  border: 1.5px solid rgba(13, 11, 9, 0.1);
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.img-remove {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.6);
  border: none;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s;
}

.image-preview:hover .img-remove {
  opacity: 1;
}

.upload-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 120px;
  height: 90px;
  border: 1.5px dashed rgba(13, 11, 9, 0.15);
  border-radius: 12px;
  cursor: pointer;
  color: var(--c-text3);
  font-family: var(--font-body);
  font-size: 12px;
  transition: all 0.25s;
}

.upload-btn:hover {
  border-color: var(--c-accent);
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.04);
}

/* ═══════════════════════════════════════════════════ */
/* 底部操作栏 */
/* ═══════════════════════════════════════════════════ */
.form-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 32px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border-top: 1px solid var(--c-border);
  z-index: 100;
  animation: footIn 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: 0.2s;
}

@keyframes footIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.word-count {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.footer-right {
  display: flex;
  gap: 12px;
}

.btn-draft,
.btn-publish {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 12px 28px;
  border-radius: 100px;
  cursor: pointer;
  transition: all 0.25s;
}

.btn-draft {
  background: var(--c-surface);
  color: var(--c-text2);
  border: 1.5px solid rgba(13, 11, 9, 0.12);
}

.btn-draft:hover:not(:disabled) {
  border-color: rgba(13, 11, 9, 0.25);
  color: var(--c-text);
}

.btn-publish {
  background: var(--c-text);
  color: #fff;
  border: none;
}

.btn-publish:hover:not(:disabled) {
  background: #2a2520;
  transform: translateY(-1px);
  box-shadow: 0 4px 16px rgba(26, 22, 20, 0.2);
}

.btn-draft:disabled,
.btn-publish:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ═══════════════════════════════════════════════════ */
/* 行程信息网格 */
/* ═══════════════════════════════════════════════════ */
.trip-info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.trip-info-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.trip-info-label {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  letter-spacing: 0.02em;
}

/* ═══════════════════════════════════════════════════ */
/* 游玩方式选择 */
/* ═══════════════════════════════════════════════════ */
.travel-style-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.travel-style-options .style-btn {
  padding: 8px 16px;
  font-size: 13px;
}

/* ═══════════════════════════════════════════════════ */
/* 标签输入 */
/* ═══════════════════════════════════════════════════ */
.tags-input-wrap {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.tags-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.1);
  padding: 4px 12px;
  border-radius: 100px;
}

.tag-remove {
  background: none;
  border: none;
  color: var(--c-accent);
  cursor: pointer;
  font-size: 16px;
  padding: 0;
  margin-left: 4px;
}

.tag-remove:hover {
  color: var(--c-text);
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 640px) {
  .tlog-form-page {
    padding: 0 16px 120px;
  }

  .style-options {
    grid-template-columns: 1fr;
  }

  .trip-info-grid {
    grid-template-columns: 1fr;
  }

  .editor-content {
    min-height: 280px;
    padding: 16px;
  }

  .form-footer {
    padding: 12px 16px;
  }
}
</style>
