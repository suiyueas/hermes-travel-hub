<template>
  <div class="review-image-uploader">
    <div class="image-upload-area">
      <div v-for="(img, idx) in modelValue" :key="idx" class="image-preview">
        <img :src="img" :alt="`图片 ${idx + 1}`" loading="lazy" class="previewable" @click="openPreview(img)" />
        <button class="remove-img-btn" type="button" @click="removeImage(idx)">×</button>
      </div>
      <label v-if="modelValue.length < max" class="upload-btn">
        <input type="file" accept="image/jpeg,image/png,image/webp" multiple hidden @change="handleUpload" />
        <span>+</span>
      </label>
    </div>
    <span v-if="uploading" class="upload-hint">上传中...</span>

    <el-dialog v-model="previewVisible" title="查看图片" width="70%" top="6vh">
      <img :src="previewUrl" alt="图片预览" class="preview-dialog-img" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import request from '@tourist/api/request'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  max: { type: Number, default: 9 }
})
const emit = defineEmits(['update:modelValue'])

const uploading = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')

const ALLOWED = ['image/jpeg', 'image/png', 'image/webp']
const MAX_SIZE = 5 * 1024 * 1024

async function handleUpload(event) {
  const files = event.target.files
  if (!files || !files.length) return
  const remaining = props.max - props.modelValue.length
  if (remaining <= 0) {
    ElMessage.warning(`最多上传 ${props.max} 张图片`)
    event.target.value = ''
    return
  }

  const candidates = []
  for (const file of Array.from(files)) {
    if (candidates.length >= remaining) break
    if (!ALLOWED.includes(file.type)) {
      ElMessage.warning(`「${file.name}」不是 JPG / PNG / WebP 图片，已跳过`)
      continue
    }
    if (file.size > MAX_SIZE) {
      ElMessage.warning(`「${file.name}」超过 5MB，已跳过`)
      continue
    }
    candidates.push(file)
  }

  uploading.value = true
  const uploaded = []
  let failed = 0
  for (const file of candidates) {
    const formData = new FormData()
    formData.append('file', file)
    try {
      const res = await request.post('/upload/image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (res.code === 200 && res.data?.url) {
        uploaded.push(res.data.url)
      } else {
        failed++
      }
    } catch (error) {
      console.error('图片上传失败:', error)
      failed++
    }
  }
  uploading.value = false
  if (uploaded.length) emit('update:modelValue', [...props.modelValue, ...uploaded])
  if (failed) ElMessage.error(`${failed} 张图片上传失败，请重试`)
  event.target.value = ''
}

function removeImage(index) {
  emit('update:modelValue', props.modelValue.filter((_, i) => i !== index))
}

function openPreview(url) {
  previewUrl.value = url
  previewVisible.value = true
}
</script>

<style scoped>
.image-upload-area { display: flex; flex-wrap: wrap; gap: 8px; }
.image-preview { position: relative; width: 72px; height: 72px; border-radius: 8px; overflow: hidden; }
.image-preview img { width: 100%; height: 100%; object-fit: cover; }
.image-preview img.previewable { cursor: zoom-in; }
.remove-img-btn {
  position: absolute; top: 2px; right: 2px; width: 18px; height: 18px;
  border: none; border-radius: 50%; background: rgba(0,0,0,0.6); color: #fff;
  line-height: 16px; font-size: 14px; cursor: pointer;
}
.upload-btn {
  width: 72px; height: 72px; border: 2px dashed var(--c-border2, rgba(0,0,0,0.15));
  border-radius: 8px; display: flex; align-items: center; justify-content: center; cursor: pointer;
  transition: border-color 0.2s;
}
.upload-btn:hover { border-color: var(--c-accent, #c8553d); }
.upload-btn span { font-size: 28px; color: var(--c-text3, #888); }
.upload-hint { display: inline-block; margin-top: 6px; font-size: 12px; color: var(--c-text3, #888); }
.preview-dialog-img { width: 100%; max-height: 75vh; object-fit: contain; display: block; }
</style>
