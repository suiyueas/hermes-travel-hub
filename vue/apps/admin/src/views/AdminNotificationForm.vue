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
          <el-option label="指定会员等级" value="member" />
          <el-option label="积分达到" value="points" />
          <el-option label="最近注册用户" value="new" />
          <el-option label="指定用户组" value="group" />
          <el-option label="指定用户" value="specific" />
          <el-option label="按角色" value="role" />
          <el-option label="按常去城市" value="city" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="form.targetType !== 'all'" label="目标条件">
        <el-select v-if="form.targetType === 'group'" v-model="form.targetCondition" placeholder="选择用户组" clearable style="width:100%">
          <el-option v-for="g in groups" :key="g.id" :label="`${g.groupName} (${g.groupCode})`" :value="g.groupCode" />
        </el-select>
        <el-input v-else v-model="form.targetCondition" :placeholder="conditionPlaceholder" />
        <div class="form-tip">{{ conditionTip }}</div>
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
import { createTask, getTask, updateTask, executeTask, getGroups } from '@tourist/api/notification'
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
  { label: '运营', value: 'operate' }, { label: 'AI', value: 'ai' },
  { label: '审核结果', value: 'audit' }, { label: '安全提醒', value: 'security' },
  { label: '内容动态', value: 'content' }
]

const conditionPlaceholder = computed(() => {
  const map = {
    member: '如：3（会员等级ID）',
    points: '如：100（最低积分）',
    new: '如：7（最近7天注册）',
    group: '如：vip_group（用户组编码）',
    specific: '如：1,2,3（多个用户ID用逗号分隔）',
    role: 'USER 或 ADMIN',
    city: '如：杭州（按用户画像中的常去城市匹配）'
  }
  return map[form.value.targetType] || '选填'
})

const conditionTip = computed(() => {
  const t = form.value.targetType
  if (t === 'group') return '也可填写 JSON：{"memberLevelId":3,"minPoints":100,"registeredDays":7}'
  if (t === 'specific') return '仅给列出的用户发送；使用用户列表页的ID'
  if (t === 'role') return 'USER=普通用户，ADMIN=管理员；留空默认 USER'
  if (t === 'city') return '匹配用户旅行画像中"已访问城市"包含该城市的用户'
  return '支持单个数值，或 JSON 条件：{"role":"USER","memberLevelId":3}'
})

const groups = ref([])

const form = ref({
  taskName: '', notificationType: 'operate', priority: 'P2',
  title: '', content: '', jumpUrl: '', targetType: 'all', targetCondition: '', scheduledAt: null,
  status: 0
})

onMounted(async () => {
  try { const res = await getGroups(); groups.value = res.data || [] } catch {}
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
          targetCondition: t.targetCondition || '',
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
    targetCondition: f.targetCondition || null,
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
      title: f.title, content: f.content, jumpUrl: f.jumpUrl,
      targetType: f.targetType, targetCondition: f.targetCondition || null
    })
    await executeTask(route.params.id)
    ElMessage.success('发送成功')
  } else {
    const res = await createTask({
      taskName: f.taskName, notificationType: f.notificationType, priority: f.priority,
      title: f.title, content: f.content, jumpUrl: f.jumpUrl,
      targetType: f.targetType, targetCondition: f.targetCondition || null,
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
.form-tip { margin-top: 6px; font-size: 12px; color: #909399; line-height: 1.5; }
</style>
