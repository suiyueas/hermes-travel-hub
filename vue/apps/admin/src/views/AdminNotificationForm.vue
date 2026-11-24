<template>
  <div class="admin-notif-form">
    <div class="page-toolbar">
      <h2>{{ isEdit ? '编辑通知' : '发送通知' }}</h2>
    </div>

    <el-form v-loading="loading" :model="form" label-width="100px" style="max-width:800px">
      <el-form-item label="任务名称">
        <el-input v-model="form.taskName" placeholder="仅后台可见" />
      </el-form-item>
      <el-form-item label="通知类型">
        <el-select v-model="form.notificationType">
          <el-option v-for="t in types" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="优先级">
        <el-select v-model="form.priority">
          <el-option label="P0 紧急" value="P0" />
          <el-option label="P1 重要" value="P1" />
          <el-option label="P2 普通" value="P2" />
        </el-select>
      </el-form-item>
      <el-form-item label="通知标题">
        <el-input v-model="form.title" />
      </el-form-item>
      <el-form-item label="通知内容">
        <el-input v-model="form.content" type="textarea" rows="4" />
      </el-form-item>
      <el-form-item label="跳转链接">
        <el-input v-model="form.jumpUrl" placeholder="可选" />
      </el-form-item>
      <el-form-item label="目标类型">
        <el-select v-model="form.targetType">
          <el-option label="全部用户" value="all" />
        </el-select>
      </el-form-item>
      <el-form-item label="定时发送">
        <el-date-picker v-model="form.scheduledAt" type="datetime" placeholder="不选则立即发送" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSave">{{ isEdit ? '保存修改' : '保存草稿' }}</el-button>
        <el-button v-if="!isEdit" type="success" @click="handleExecute">立即发送</el-button>
        <el-button v-if="isEdit && canExecute" type="success" @click="handleExecute">立即发送</el-button>
        <el-button @click="router.push('/notifications')">返回</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { createTask, getTask, updateTask, executeTask } from '@tourist/api/notification'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()

const isEdit = computed(() => !!route.params.id)
const loading = ref(false)

// 草稿(0)和待发送(1)状态允许执行发送
const canExecute = computed(() => {
  const s = form.value.status
  return s === 0 || s === 1 || s == null
})

const types = [
  { label: '订单', value: 'order' }, { label: '会员', value: 'member' },
  { label: '系统', value: 'system' }, { label: '互动', value: 'interact' },
  { label: '运营', value: 'operate' }, { label: 'AI', value: 'ai' }
]

const form = ref({
  taskName: '', notificationType: 'operate', priority: 'P2',
  title: '', content: '', jumpUrl: '', targetType: 'all', scheduledAt: null,
  status: 0
})

onMounted(async () => {
  if (isEdit.value) {
    loading.value = true
    try {
      const res = await getTask(route.params.id)
      if (res.data) {
        const t = res.data
        form.value = {
          taskName: t.taskName || '',
          notificationType: t.notificationType || 'operate',
          priority: t.priority || 'P2',
          title: t.title || '',
          content: t.content || '',
          jumpUrl: t.jumpUrl || '',
          targetType: t.targetType || 'all',
          scheduledAt: t.scheduledAt || null,
          status: t.status
        }
      }
    } catch (e) {
      ElMessage.error('加载任务失败')
      router.push('/notifications')
    } finally {
      loading.value = false
    }
  }
})

async function handleSave() {
  const f = form.value
  const data = {
    taskName: f.taskName,
    notificationType: f.notificationType,
    priority: f.priority,
    title: f.title,
    content: f.content,
    jumpUrl: f.jumpUrl,
    targetType: f.targetType,
    scheduledAt: f.scheduledAt ? new Date(f.scheduledAt).toISOString() : null
  }

  if (isEdit.value) {
    const res = await updateTask(route.params.id, data)
    if (res.data !== undefined) { ElMessage.success('保存成功'); router.push('/notifications') }
  } else {
    const res = await createTask(data)
    if (res.data) { ElMessage.success('保存成功'); router.push('/notifications') }
  }
}

async function handleExecute() {
  const f = form.value
  if (isEdit.value) {
    // 编辑模式：先更新再执行
    await updateTask(route.params.id, {
      taskName: f.taskName, notificationType: f.notificationType, priority: f.priority,
      title: f.title, content: f.content, jumpUrl: f.jumpUrl, targetType: f.targetType
    })
    await executeTask(route.params.id)
    ElMessage.success('发送成功')
  } else {
    const res = await createTask({
      taskName: f.taskName, notificationType: f.notificationType, priority: f.priority,
      title: f.title, content: f.content, jumpUrl: f.jumpUrl, targetType: f.targetType,
      scheduledAt: null, status: 0
    })
    if (res.data) {
      await executeTask(res.data.id)
      ElMessage.success('发送成功')
    }
  }
  router.push('/notifications')
}
</script>

<style scoped>
.admin-notif-form { padding: 20px; }
.page-toolbar { margin-bottom: 20px; }
.page-toolbar h2 { margin: 0; font-size: 20px; }
</style>
