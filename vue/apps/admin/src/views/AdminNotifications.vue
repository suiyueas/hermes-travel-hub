<template>
  <div class="admin-notifications">
    <div class="page-header"><div class="header-left"><h2 class="page-title">通知管理</h2><span class="page-subtitle">共 {{ total }} 条通知任务</span></div><div class="header-right"><button class="btn-secondary" @click="$router.push('/notifications/users')">用户视角</button><button class="btn-add" @click="$router.push('/notifications/send')">+ 发送通知</button></div></div>
    <div class="filter-bar"><select v-model="filterStatus" @change="loadData" class="filter-select"><option :value="null">全部状态</option><option :value="0">草稿</option><option :value="1">待发送</option><option :value="3">已发送</option><option :value="4">已取消</option></select><select v-model="filterType" @change="loadData" class="filter-select"><option value="">全部类型</option><option value="order">订单</option><option value="member">会员</option><option value="system">系统</option><option value="interact">互动</option><option value="operate">运营</option><option value="ai">AI</option><option value="audit">审核</option><option value="security">安全</option><option value="content">内容</option></select><div class="search-box"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg><input v-model="filterKeyword" placeholder="搜索标题..." @keyup.enter="loadData" /></div><button class="btn-search" @click="loadData">搜索</button></div>
    <div class="table-wrapper"><table class="data-table"><thead><tr><th style="width:60px">ID</th><th style="width:150px">任务名称</th><th>标题</th><th style="width:70px">类型</th><th style="width:80px">目标人数</th><th style="width:70px">已读率</th><th style="width:70px">状态</th><th style="width:150px">创建时间</th><th style="width:180px">操作</th></tr></thead><tbody><tr v-for="row in tasks" :key="row.id"><td class="cell-id">#{{ row.id }}</td><td><span class="item-name">{{ row.taskName }}</span></td><td><div class="summary-cell">{{ row.title }}</div></td><td>{{ typeLabel(row.notificationType) }}</td><td>{{ row.targetCount || 0 }}</td><td>{{ row.readRate ? row.readRate + '%' : '-' }}</td><td><span class="status-tag" :class="statusClass(row.status)">{{ statusLabel(row.status) }}</span></td><td class="cell-time">{{ row.createdAt }}</td><td><div class="action-btns"><button v-if="row.status===0||row.status===1" class="action-btn approve" @click="handleExecute(row)">执行</button><button v-if="row.status===0||row.status===1" class="action-btn del" @click="handleCancel(row)">取消</button><button v-if="row.status===0||row.status===1||row.status===5" class="action-btn edit" @click="$router.push(`/notifications/edit/${row.id}`)">编辑</button>
          <button v-if="row.status===3||row.status===4" class="action-btn" @click="openLogs(row)">记录</button>
          <button class="action-btn" @click="copyTask(row)">复制</button></div></td></tr><tr v-if="!loading && tasks.length === 0"><td colspan="9" class="empty-row">暂无通知数据</td></tr></tbody></table></div>
    <div class="pagination" v-if="total > pageSize"><button :disabled="pageNum <= 1" @click="pageNum--; loadData()">上一页</button><span class="page-info">第 {{ pageNum }} / {{ totalPages }} 页 (共 {{ total }} 条)</span><button :disabled="pageNum >= totalPages" @click="pageNum++; loadData()">下一页</button></div>

    <el-dialog v-model="logsVisible" :title="`发送记录 · ${logTaskName}`" width="640px">
      <div v-loading="logsLoading">
        <p v-if="!logsLoading && !logs.length" class="logs-empty">该任务没有送达记录（可能目标人数为 0）。</p>
        <table v-else class="logs-table">
          <thead><tr><th>用户ID</th><th>渠道</th><th>状态</th><th>时间</th><th>错误信息</th></tr></thead>
          <tbody>
            <tr v-for="log in logs" :key="log.id">
              <td>{{ log.userId }}</td>
              <td>{{ log.channel }}</td>
              <td>{{ log.status === 1 ? '已送达' : '失败' }}</td>
              <td>{{ log.sentAt || log.createdAt }}</td>
              <td>{{ log.errorMsg || '-' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getTasks, executeTask, cancelTask, getTaskLogs, createTask } from '@tourist/api/notification'
import { ElMessage } from 'element-plus'
const router = useRouter()
const tasks = ref([]); const loading = ref(false); const total = ref(0); const pageNum = ref(1); const pageSize = 20
const filterStatus = ref(null); const filterType = ref(''); const filterKeyword = ref('')
const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)
function statusLabel(s) { return {0:'草稿',1:'待发送',2:'发送中',3:'已发送',4:'已取消',5:'失败'}[s]||'未知' }
function statusClass(s) { return s===3?'pass':s===4?'reject':s===5?'reject':'pending' }
function typeLabel(t) { return {order:'订单',member:'会员',system:'系统',interact:'互动',operate:'运营',ai:'AI',audit:'审核',security:'安全',content:'内容'}[t]||t }
async function loadData() { loading.value = true; try { const res = await getTasks({pageNum:pageNum.value,pageSize,status:filterStatus.value,type:filterType.value||undefined,keyword:filterKeyword.value||undefined}); if(res.data){ tasks.value = res.data.records||[]; total.value = res.data.total||0 } } catch(e){ console.error(e) } finally { loading.value = false } }
async function handleExecute(row) { try { await executeTask(row.id); ElMessage.success('执行成功'); loadData() } catch{} }
async function handleCancel(row) { try { await cancelTask(row.id); ElMessage.success('已取消'); loadData() } catch{} }

// 发送记录：复用后端已有的 /tasks/{id}/logs
const logsVisible = ref(false); const logs = ref([]); const logsLoading = ref(false); const logTaskName = ref('')
async function openLogs(row) {
  logTaskName.value = row.taskName || `#${row.id}`
  logsVisible.value = true; logsLoading.value = true; logs.value = []
  try { const res = await getTaskLogs(row.id, { pageNum: 1, pageSize: 100 }); logs.value = res.data || [] } catch { ElMessage.error('加载发送记录失败') } finally { logsLoading.value = false }
}

// 复制任务：以原任务为模板新建草稿，不继承执行状态/统计
async function copyTask(row) {
  try {
    const res = await createTask({
      taskName: `${row.taskName || '通知'}（副本）`,
      notificationType: row.notificationType, priority: row.priority,
      title: row.title, content: row.content, jumpUrl: row.jumpUrl,
      targetType: row.targetType, targetCondition: row.targetCondition || null,
      scheduledAt: null, status: 0
    })
    if (res.data?.id) {
      ElMessage.success('已复制为草稿')
      router.push(`/notifications/edit/${res.data.id}`)
    }
  } catch { ElMessage.error('复制失败') }
}
onMounted(loadData)
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
.admin-notifications { --primary: #C8553D; --accent: #F28F3B; --font-display: 'DM Serif Display','Noto Serif SC',Georgia,serif; --font-body: 'Crimson Pro','Noto Serif SC',Georgia,serif; padding-bottom: 32px; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) both; }
.page-title { font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px; position: relative; display: inline-block; }
.page-title::after { content: ''; position: absolute; bottom: -4px; left: 0; width: 48px; height: 3px; border-radius: 2px; background: linear-gradient(90deg,var(--primary),var(--accent)); }
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }
.header-right { display: flex; gap: 10px; }
.btn-add { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; } .btn-add:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.btn-secondary { padding: 10px 18px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; color: #1A1614; font-family: var(--font-body); font-size: 14px; cursor: pointer; } .btn-secondary:hover { border-color: var(--primary); color: var(--primary); }
.filter-bar { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.1s both; }
.filter-select { padding: 10px 14px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; color: #1A1614; outline: none; cursor: pointer; }
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 180px; background: #fff; border: 1px solid rgba(0,0,0,0.08); border-radius: 10px; padding: 10px 14px; }
.search-box:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.search-box svg { color: #8A8580; flex-shrink: 0; } .search-box input { flex: 1; border: none; outline: none; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: transparent; }
.btn-search { padding: 10px 22px; border-radius: 10px; border: none; background: linear-gradient(135deg, #C8553D, #B9472F); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; } .btn-search:hover { background: linear-gradient(135deg, #B9472F, #A63C27); }
.table-wrapper { background: #fff; border-radius: 14px; border: 1px solid rgba(0,0,0,0.04); overflow-x: auto; animation: revealUp 0.6s cubic-bezier(0.16,1,0.3,1) 0.15s both; }
.data-table { width: 100%; border-collapse: collapse; min-width: 900px; }
.data-table th { text-align: left; padding: 14px 16px; font-family: var(--font-body); font-size: 12px; color: #8A8580; text-transform: uppercase; letter-spacing: 0.06em; border-bottom: 1px solid rgba(0,0,0,0.06); background: #FAF9F7; }
.data-table td { padding: 14px 16px; font-family: var(--font-body); font-size: 14px; color: #1A1614; border-bottom: 1px solid rgba(0,0,0,0.04); vertical-align: middle; }
.data-table tr:hover td { background: #FAF9F7; }
.cell-id { color: #8A8580; font-size: 13px; } .cell-time { color: #8A8580; font-size: 13px; white-space: nowrap; } .item-name { font-weight: 600; } .summary-cell { max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .empty-row { text-align: center; padding: 48px; color: #8A8580; }
.status-tag { display: inline-block; padding: 4px 10px; border-radius: 6px; font-size: 12px; font-weight: 600; } .status-tag.pending { background: rgba(242,143,59,0.1); color: #F28F3B; } .status-tag.pass { background: rgba(42,157,143,0.1); color: #2A9D8F; } .status-tag.reject { background: rgba(230,57,70,0.1); color: #E63946; }
.action-btns { display: flex; gap: 6px; } .action-btn { padding: 5px 10px; border-radius: 6px; font-family: var(--font-body); font-size: 12px; border: 1px solid rgba(0,0,0,0.08); background: #fff; cursor: pointer; } .action-btn.edit:hover { background: rgba(200,85,61,.10); border-color: var(--primary); color: var(--primary); } .action-btn.approve:hover { background: #2A9D8F; border-color: #2A9D8F; color: #fff; } .action-btn.del { color: #C8553D; border-color: rgba(200,85,61,0.2); } .action-btn.del:hover { background: #C8553D; color: #fff; }
.pagination { display: flex; justify-content: center; align-items: center; gap: 16px; margin-top: 24px; } .pagination button { padding: 10px 20px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.08); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; } .pagination button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); } .pagination button:disabled { opacity: 0.4; cursor: not-allowed; } .page-info { font-family: var(--font-body); font-size: 14px; color: #8A8580; }
.logs-empty { text-align: center; color: #8A8580; padding: 40px 0; font-family: var(--font-body); }
.logs-table { width: 100%; border-collapse: collapse; font-family: var(--font-body); font-size: 13px; }
.logs-table th, .logs-table td { padding: 8px 10px; text-align: left; border-bottom: 1px solid rgba(0,0,0,0.06); }
.logs-table th { color: #8A8580; font-weight: 600; background: #FAF9F7; }
</style>