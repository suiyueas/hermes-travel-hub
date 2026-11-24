<template>
  <div class="user-notifications">
    <!-- 页面标题 -->
    <div class="page-toolbar">
      <h2>👤 用户通知查询</h2>
      <div class="toolbar-actions">
        <el-button @click="$router.push('/notifications')">📋 任务视角</el-button>
        <el-button type="primary" @click="handleExport">📥 导出</el-button>
      </div>
    </div>

    <!-- 用户搜索 -->
    <el-card class="search-card" shadow="never">
      <el-form :inline="true" @submit.prevent="handleSearch">
        <el-form-item label="用户ID">
          <el-input
            v-model="searchForm.userId"
            placeholder="请输入用户ID"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="用户名/邮箱">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索用户名或邮箱"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 用户信息卡片 -->
    <el-card v-if="selectedUser" class="user-info-card" shadow="never">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="info-item">
            <span class="info-label">用户ID</span>
            <span class="info-value">{{ selectedUser.id }}</span>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="info-item">
            <span class="info-label">用户名</span>
            <span class="info-value">{{ selectedUser.username }}</span>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="info-item">
            <span class="info-label">邮箱</span>
            <span class="info-value">{{ selectedUser.email || '-' }}</span>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="info-item">
            <span class="info-label">会员等级</span>
            <el-tag :type="vipTagType(selectedUser.memberLevel)" size="small">
              {{ vipLabel(selectedUser.memberLevel) }}
            </el-tag>
          </div>
        </el-col>
      </el-row>
      <el-divider style="margin: 14px 0" />
      <el-row :gutter="20" class="stats-row">
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-number">{{ summary.total }}</div>
            <div class="stat-desc">通知总数</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item unread">
            <div class="stat-number">{{ summary.unread }}</div>
            <div class="stat-desc">未读</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item read">
            <div class="stat-number">{{ summary.read }}</div>
            <div class="stat-desc">已读</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item deleted">
            <div class="stat-number">{{ summary.deleted }}</div>
            <div class="stat-desc">已删除</div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 通知列表 -->
    <el-card class="list-card" shadow="never">
      <div class="list-toolbar">
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 120px" @change="loadData">
          <el-option label="全部" value="all" />
          <el-option label="未读" value="unread" />
          <el-option label="已读" value="read" />
          <el-option label="已删除" value="deleted" />
        </el-select>
        <el-select v-model="filter.type" placeholder="全部类型" clearable style="width: 120px" @change="loadData">
          <el-option label="订单" value="order" />
          <el-option label="会员" value="member" />
          <el-option label="系统" value="system" />
          <el-option label="互动" value="interact" />
          <el-option label="运营" value="operate" />
          <el-option label="AI" value="ai" />
        </el-select>
        <el-date-picker
          v-model="filter.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 260px"
          @change="loadData"
        />
        <el-button @click="loadData">筛选</el-button>
      </div>

      <el-table :data="notifications" v-loading="loading" stripe empty-text="请先搜索用户以查看通知">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="notificationType" label="类型" width="80">
          <template #default="{ row }">{{ typeLabel(row.notificationType) }}</template>
        </el-table-column>
        <el-table-column prop="taskName" label="来源任务" width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.taskName || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.isActive === 0" type="info" size="small">已删除</el-tag>
            <el-tag v-else-if="row.isRead === 1" type="success" size="small">已读</el-tag>
            <el-tag v-else type="danger" size="small">未读</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              size="small"
              link
              type="primary"
              @click="showDetail(row)"
            >详情</el-button>
            <el-button
              v-if="row.isActive === 1 && row.isRead === 0"
              size="small"
              link
              type="success"
              @click="handleMarkRead(row)"
            >标记已读</el-button>
            <el-button
              v-if="row.isActive === 1"
              size="small"
              link
              type="danger"
              @click="handleDelete(row)"
            >删除</el-button>
            <el-button
              v-if="row.isActive === 0"
              size="small"
              link
              type="warning"
              @click="handleRestore(row)"
            >恢复</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="total > pageSize"
        style="margin-top: 16px"
        :total="total"
        :page-size="pageSize"
        v-model:current-page="pageNum"
        layout="prev, pager, next"
        @current-change="loadData"
      />
    </el-card>

    <!-- 通知详情弹窗 -->
    <el-dialog v-model="detailVisible" title="通知详情" width="560px">
      <template v-if="currentNotification">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="通知ID">{{ currentNotification.id }}</el-descriptions-item>
          <el-descriptions-item label="用户ID">{{ currentNotification.userId }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ currentNotification.username }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ typeLabel(currentNotification.notificationType) }}</el-descriptions-item>
          <el-descriptions-item label="优先级">{{ currentNotification.priority || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag v-if="currentNotification.isActive === 0" type="info" size="small">已删除</el-tag>
            <el-tag v-else-if="currentNotification.isRead === 1" type="success" size="small">已读</el-tag>
            <el-tag v-else type="danger" size="small">未读</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="来源任务">{{ currentNotification.taskName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ currentNotification.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="标题" :span="2">{{ currentNotification.title }}</el-descriptions-item>
          <el-descriptions-item label="内容" :span="2">
            <div style="white-space: pre-wrap; max-height: 200px; overflow-y: auto;">{{ currentNotification.content }}</div>
          </el-descriptions-item>
          <el-descriptions-item v-if="currentNotification.jumpUrl" label="跳转链接" :span="2">
            {{ currentNotification.jumpUrl }}
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  getUserNotifications,
  searchUsers,
  getUserNotificationStats,
  adminMarkUserNotificationRead,
  adminRestoreUserNotification,
  adminDeleteUserNotification,
  exportUserNotifications
} from '@tourist/api/notification'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const notifications = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 20

const selectedUser = ref(null)
const summary = reactive({ total: 0, unread: 0, read: 0, deleted: 0 })

const searchForm = reactive({ userId: '', keyword: '' })
const filter = reactive({ status: 'all', type: '', dateRange: null })

// 详情弹窗
const detailVisible = ref(false)
const currentNotification = ref(null)

function typeLabel(t) {
  return { order: '订单', member: '会员', system: '系统', interact: '互动', operate: '运营', ai: 'AI' }[t] || t
}

function vipTagType(level) {
  if (level == null || level === 0) return 'info'
  if (level === 1) return 'success'
  if (level >= 2) return 'warning'
  return 'info'
}

function vipLabel(level) {
  if (level == null || level === 0) return '免费用户'
  if (level === 1) return 'VIP会员'
  if (level >= 2) return '白金会员'
  return '普通用户'
}

async function handleSearch() {
  const { userId, keyword } = searchForm

  if (userId) {
    // 按用户ID搜索
    selectedUser.value = { id: Number(userId), username: '--', email: '--', memberLevel: null }
    await loadUserStats(Number(userId))
    await loadData()
    return
  }

  if (keyword) {
    // 按关键词搜索用户
    try {
      const res = await searchUsers(keyword)
      if (res.data && res.data.length > 0) {
        // 如果只有一个结果，直接选中
        if (res.data.length === 1) {
          const user = res.data[0]
          selectedUser.value = user
          await loadUserStats(user.id)
          await loadData()
        } else {
          // 多个结果，取第一个
          const user = res.data[0]
          selectedUser.value = user
          ElMessage.info(`找到 ${res.data.length} 个用户，默认显示第一个：${user.username}`)
          await loadUserStats(user.id)
          await loadData()
        }
      } else {
        ElMessage.warning('未找到匹配的用户')
        selectedUser.value = null
        notifications.value = []
        total.value = 0
        resetSummary()
      }
    } catch (e) {
      console.error(e)
      ElMessage.error('搜索用户失败')
    }
    return
  }

  ElMessage.warning('请输入用户ID或用户名关键字')
}

function handleReset() {
  searchForm.userId = ''
  searchForm.keyword = ''
  selectedUser.value = null
  notifications.value = []
  total.value = 0
  resetSummary()
  filter.status = 'all'
  filter.type = ''
  filter.dateRange = null
}

function resetSummary() {
  summary.total = 0
  summary.unread = 0
  summary.read = 0
  summary.deleted = 0
}

async function loadUserStats(userId) {
  try {
    const res = await getUserNotificationStats(userId)
    if (res.data) {
      summary.total = res.data.total || 0
      summary.unread = res.data.unread || 0
      summary.read = res.data.read || 0
      summary.deleted = res.data.deleted || 0
    }
  } catch (e) {
    console.error(e)
  }
}

async function loadData() {
  if (!selectedUser.value) return

  const userId = selectedUser.value.id
  loading.value = true
  try {
    const params = {
      userId,
      pageNum: pageNum.value,
      pageSize,
      status: filter.status,
      type: filter.type || undefined,
      startDate: filter.dateRange ? filter.dateRange[0] : undefined,
      endDate: filter.dateRange ? filter.dateRange[1] : undefined
    }
    const res = await getUserNotifications(params)
    if (res.data) {
      notifications.value = res.data.records || []
      total.value = res.data.total || 0
    }
    await loadUserStats(userId)
  } catch (e) {
    console.error(e)
    ElMessage.error('加载通知列表失败')
  } finally {
    loading.value = false
  }
}

async function handleMarkRead(row) {
  try {
    await adminMarkUserNotificationRead(row.id)
    ElMessage.success('已标记为已读')
    await loadData()
  } catch (e) {
    console.error(e)
    ElMessage.error('操作失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定要删除此通知吗？', '确认删除', { type: 'warning' })
    await adminDeleteUserNotification(row.id)
    ElMessage.success('已删除')
    await loadData()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') {
      console.error(e)
      ElMessage.error('删除失败')
    }
  }
}

async function handleRestore(row) {
  try {
    await adminRestoreUserNotification(row.id)
    ElMessage.success('已恢复')
    await loadData()
  } catch (e) {
    console.error(e)
    ElMessage.error('恢复失败')
  }
}

function showDetail(row) {
  currentNotification.value = row
  detailVisible.value = true
}

async function handleExport() {
  if (!selectedUser.value) {
    ElMessage.warning('请先搜索用户')
    return
  }
  try {
    const params = {
      userId: selectedUser.value.id,
      startDate: filter.dateRange ? filter.dateRange[0] : undefined,
      endDate: filter.dateRange ? filter.dateRange[1] : undefined
    }
    const res = await exportUserNotifications(params)
    const blob = new Blob([res], { type: 'text/csv;charset=UTF-8' })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `user_notifications_${selectedUser.value.id}.csv`
    link.click()
    URL.revokeObjectURL(link.href)
    ElMessage.success('导出成功')
  } catch (e) {
    console.error(e)
    ElMessage.error('导出失败')
  }
}
</script>

<style scoped>
.user-notifications {
  padding: 4px 0;
}

.page-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-toolbar h2 {
  margin: 0;
  font-size: 22px;
  font-family: var(--font-display, 'DM Serif Display', serif);
  color: var(--bg-sidebar, #1E1B18);
}

.toolbar-actions {
  display: flex;
  gap: 10px;
}

/* 搜索卡片 */
.search-card {
  margin-bottom: 16px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(8px);
}

.search-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.search-card :deep(.el-form-item) {
  margin-bottom: 0;
}

/* 用户信息卡片 */
.user-info-card {
  margin-bottom: 16px;
  border: 1px solid rgba(200, 85, 61, 0.1);
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(200, 85, 61, 0.04), rgba(242, 143, 59, 0.04));
}

.user-info-card :deep(.el-card__body) {
  padding: 18px 24px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.info-label {
  font-size: 12px;
  color: #999;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.info-value {
  font-size: 15px;
  color: #333;
  font-weight: 500;
}

.stats-row {
  margin-top: 4px;
}

.stat-item {
  text-align: center;
  padding: 8px;
}

.stat-number {
  font-size: 28px;
  font-weight: 700;
  font-family: var(--font-display, 'DM Serif Display', serif);
  color: #333;
}

.stat-desc {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.stat-item.unread .stat-number { color: #E87461; }
.stat-item.read .stat-number { color: #67C23A; }
.stat-item.deleted .stat-number { color: #909399; }

/* 列表卡片 */
.list-card {
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(8px);
}

.list-card :deep(.el-card__body) {
  padding: 20px;
}

.list-toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
  align-items: center;
}

/* 表格覆盖 */
:deep(.el-table) {
  --el-table-border-color: rgba(0, 0, 0, 0.04);
}

:deep(.el-table th.el-table__cell) {
  background: rgba(200, 85, 61, 0.04);
  color: #555;
  font-weight: 600;
  font-size: 13px;
}

:deep(.el-table .el-button--small.is-link) {
  font-weight: 500;
}

/* 响应式 */
@media (max-width: 768px) {
  .search-card :deep(.el-form) {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .list-toolbar {
    flex-direction: column;
  }

  .list-toolbar .el-select,
  .list-toolbar .el-date-picker {
    width: 100% !important;
  }
}
</style>
