<template>
  <div class="detail-editor">
    <div class="editor-toolbar">
      <span class="editor-label">详细介绍</span>
      <div class="toolbar-actions">
        <button type="button" class="btn-ai" :disabled="!id || generating" @click="generate">
          {{ generating ? '生成中...' : '✦ AI 一键生成' }}
        </button>
        <button type="button" class="btn-add" @click="addSection">+ 添加分段</button>
      </div>
    </div>
    <p v-if="!id" class="editor-hint">提示：先保存内容后，即可使用 AI 一键生成详细介绍。</p>
    <p v-else class="editor-hint">生成后会写入数据库并同步到用户端详情；可继续手动修改任意分段。</p>

    <div v-if="sections.length" class="section-list">
      <div v-for="(section, index) in sections" :key="index" class="section-row">
        <div class="section-head">
          <input
            v-model="section.title"
            class="section-title"
            maxlength="30"
            placeholder="小标题，例如：核心看点"
            @input="sync"
          />
          <button type="button" class="btn-remove" @click="removeSection(index)">删除</button>
        </div>
        <textarea
          v-model="section.body"
          rows="3"
          maxlength="800"
          placeholder="详细介绍正文，建议 80~150 字"
          @input="sync"
        ></textarea>
      </div>
    </div>
    <p v-else class="editor-empty">暂无详细介绍，可点击「AI 一键生成」或手动添加分段。</p>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import request from '@tourist/api/request'

const props = defineProps({
  modelValue: { type: [String, null], default: '' },
  type: { type: String, required: true },
  id: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue'])

const sections = ref([])
const generating = ref(false)

function parse(value) {
  if (!value) return []
  try {
    const arr = JSON.parse(value)
    if (!Array.isArray(arr)) return []
    return arr.map(item => ({
      title: String(item?.title || ''),
      body: String(item?.body || '')
    }))
  } catch {
    return []
  }
}

watch(() => props.modelValue, value => {
  sections.value = parse(value)
}, { immediate: true })

function sync() {
  emit('update:modelValue', sections.value.length ? JSON.stringify(sections.value) : '')
}

function addSection() {
  sections.value.push({ title: '', body: '' })
  sync()
}

function removeSection(index) {
  sections.value.splice(index, 1)
  sync()
}

async function generate() {
  if (!props.id || generating.value) return
  generating.value = true
  try {
    const res = await request.post(`/admin/content/${props.type}/${props.id}/generate-detail`)
    const list = res?.data
    if (Array.isArray(list) && list.length) {
      sections.value = list.map(item => ({
        title: String(item?.title || ''),
        body: String(item?.body || '')
      }))
      sync()
    }
  } finally {
    generating.value = false
  }
}
</script>

<style scoped>
.detail-editor { border: 1px solid var(--border, #e8e3dc); border-radius: 12px; padding: 14px; margin-top: 4px; }
.editor-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.editor-label { font-size: 14px; font-weight: 600; color: var(--text, #2d2a26); }
.toolbar-actions { display: flex; gap: 8px; }
.btn-ai, .btn-add, .btn-remove {
  border-radius: 8px; cursor: pointer; font-size: 12px; padding: 6px 12px; border: 1px solid transparent;
}
.btn-ai { background: linear-gradient(135deg, #E76F51, #d95d3d); color: #fff; }
.btn-ai:disabled { opacity: .5; cursor: not-allowed; }
.btn-add { background: #fff; border-color: #d9d3cc; color: #4a4540; }
.btn-remove { background: transparent; border-color: #e3ddd6; color: #a8523c; }
.editor-hint { font-size: 12px; color: #9a938c; margin: 8px 0 10px; }
.editor-empty { font-size: 13px; color: #aaa39b; padding: 12px 0; }
.section-list { display: flex; flex-direction: column; gap: 12px; }
.section-row { border: 1px solid #f0ebe5; border-radius: 10px; padding: 10px; background: #fffdfb; }
.section-head { display: flex; gap: 8px; margin-bottom: 8px; }
.section-title { flex: 1; border: 1px solid #e6dfd8; border-radius: 8px; padding: 6px 10px; font-size: 13px; }
.section-row textarea { width: 100%; box-sizing: border-box; border: 1px solid #e6dfd8; border-radius: 8px; padding: 8px 10px; font-size: 13px; line-height: 1.6; resize: vertical; }
</style>
