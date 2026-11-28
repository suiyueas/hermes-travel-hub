<template>
  <div class="admin-comment">
    <div class="page-header">
      <div>
        <h2 class="page-title">评论审核</h2>
        <span class="page-subtitle">待审核评论不对外显示，审核通过后才进入公开列表</span>
      </div>
      <button class="btn-refresh" @click="load">刷新</button>
    </div>

    <div class="filter-bar">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="tab-btn"
        :class="{ active: status === tab.value }"
        @click="status = tab.value; load()"
      >{{ tab.label }}</button>
    </div>

    <div class="table-wrapper">
      <table class="data-table">
        <thead>
          <tr>
            <th style="width:60px">ID</th>
            <th style="width:110px">用户</th>
            <th style="width:150px">关联内容</th>
            <th>评论内容</th>
            <th style="width:120px">时间</th>
            <th style="width:200px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in comments" :key="c.id">
            <td class="cell-id">#{{ c.id }}</td>
            <td>{{ c.username || '用户' + c.user_id }}</td>
            <td>{{ c.travelogue_title || ('#' + (c.travelogue_id || c.culture_id)) }}</td>
            <td><div class="comment-text">{{ c.content }}</div><div v-if="c.reject_reason" class="reject-reason">已驳回：{{ c.reject_reason }}</div></td>
            <td class="cell-time">{{ formatDate(c.created_at) }}</td>
            <td>
              <div class="action-btns" v-if="c.status === 0">
                <button class="action-btn approve" @click="doAudit(c, 1)">通过</button>
                <button class="action-btn reject" @click="doAudit(c, 2)">驳回</button>
              </div>
              <span v-else class="status-tag" :class="c.status === 1 ? 'pass' : 'reject'">
                {{ c.status === 1 ? '已通过' : '已驳回' }}
              </span>
            </td>
          </tr>
          <tr v-if="!loading && !comments.length"><td colspan="6" class="empty-row">当前队列暂无记录</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminComments, auditComment } from '@tourist/api/adminComment'
import { ElMessage, ElMessageBox } from 'element-plus'

const comments = ref([])
const status = ref(0)
const loading = ref(false)
const tabs = [
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '已驳回', value: 2 }
]

async function load() {
  loading.value = true
  try {
    const res = await getAdminComments(status.value)
    comments.value = res.data || []
  } catch (e) { console.error('加载评论失败', e) }
  finally { loading.value = false }
}

async function doAudit(comment, target) {
  try {
    let reason = ''
    if (target === 2) {
      const { value } = await ElMessageBox.prompt('请填写驳回理由', '驳回评论', {
        confirmButtonText: '确认驳回', cancelButtonText: '取消', inputPlaceholder: '例如：包含广告信息'
      })
      reason = value || ''
    }
    await auditComment(comment.id, { status: target, rejectReason: reason })
    ElMessage.success(target === 1 ? '已通过' : '已驳回')
    load()
  } catch (e) { /* 取消或失败 */ }
}

function formatDate(d) {
  if (!d) return ''
  const dt = new Date(d)
  return dt.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' }) + ' ' +
    dt.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

onMounted(load)
</script>

<style scoped>
.admin-comment { padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.page-title { margin: 0 0 4px; font-size: 24px; color: #1A1614; }
.page-subtitle { font-size: 13px; color: #9A9590; }
.btn-refresh, .tab-btn { padding: 8px 18px; border: 1px solid rgba(0,0,0,.1); border-radius: 8px; background: #fff; color: #5A5550; font-size: 13px; cursor: pointer; }
.filter-bar { display: flex; gap: 8px; margin-bottom: 16px; }
.tab-btn.active { background: #C8553D; border-color: #C8553D; color: #fff; }
.table-wrapper { background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 14px; overflow: hidden; }
.data-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.data-table th { text-align: left; padding: 12px 14px; background: #FAF8F5; color: #5A5550; font-weight: 600; }
.data-table td { padding: 12px 14px; border-top: 1px solid rgba(0,0,0,.05); color: #3A3535; vertical-align: top; }
.cell-id { color: #9A9590; }
.cell-time { color: #9A9590; font-size: 12px; }
.comment-text { line-height: 1.6; }
.reject-reason { color: #E63946; font-size: 12px; margin-top: 4px; }
.action-btns { display: flex; gap: 6px; }
.action-btn { padding: 5px 12px; border: 1px solid rgba(0,0,0,.1); border-radius: 6px; background: #fff; font-size: 12px; cursor: pointer; }
.action-btn.approve { color: #2A9D8F; border-color: rgba(42,157,143,.4); }
.action-btn.reject { color: #E63946; border-color: rgba(230,57,70,.4); }
.status-tag { padding: 3px 10px; border-radius: 100px; font-size: 12px; }
.status-tag.pass { background: rgba(42,157,143,.1); color: #2A9D8F; }
.status-tag.reject { background: rgba(230,57,70,.1); color: #E63946; }
.empty-row { text-align: center; padding: 50px 0; color: #9A9590; }
</style>
