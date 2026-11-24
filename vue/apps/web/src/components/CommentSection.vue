<template>
  <section class="comment-section">
    <h3 class="comment-title">
      评论
      <span class="comment-count">({{ totalComments }})</span>
    </h3>

    <!-- 评论输入框 -->
    <div class="comment-input-wrap">
      <div class="comment-avatar">{{ userInitial }}</div>
      <div class="comment-input-box">
        <textarea
          v-model="newComment"
          class="comment-textarea"
          placeholder="写下你的评论..."
          rows="2"
          @focus="commentFocused = true"
        />
        <div class="comment-actions" v-if="commentFocused || newComment.trim()">
          <button class="comment-cancel" @click="cancelComment">取消</button>
          <button
            class="comment-submit"
            :disabled="!newComment.trim() || submittingComment"
            @click="submitComment"
          >
            {{ submittingComment ? '发送中...' : '发表评论' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 评论排序 -->
    <div class="comment-sort">
      <button
        class="sort-btn"
        :class="{ active: commentSort === 'hot' }"
        @click="changeSort('hot')"
      >热门</button>
      <button
        class="sort-btn"
        :class="{ active: commentSort === 'new' }"
        @click="changeSort('new')"
      >最新</button>
    </div>

    <!-- 评论列表 -->
    <div class="comment-list">
      <div v-for="comment in comments" :key="comment.id" class="comment-item">
        <div class="comment-main">
          <div class="comment-avatar">{{ comment.username?.charAt(0) || '?' }}</div>
          <div class="comment-body">
            <div class="comment-header">
              <span class="comment-user">{{ comment.username }}</span>
              <span class="comment-time">{{ formatDate(comment.createdAt) }}</span>
            </div>
            <p class="comment-text">{{ comment.content }}</p>
            <div class="comment-footer">
              <button class="comment-like" :class="{ liked: comment.isLikedByMe }" @click="handleCommentLike(comment)">
                <svg width="14" height="14" viewBox="0 0 24 24" :fill="comment.isLikedByMe ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
                {{ comment.likesCount || '' }}
              </button>
              <button class="comment-reply-btn" @click="startReply(comment)">回复</button>
              <button v-if="comment.isOwner" class="comment-delete-btn" @click="handleDeleteComment(comment)">删除</button>
            </div>

            <!-- 子评论 -->
            <div class="child-comments" v-if="comment.children && comment.children.length">
              <div v-for="child in comment.children" :key="child.id" class="child-comment">
                <div class="child-avatar">{{ child.username?.charAt(0) || '?' }}</div>
                <div class="child-body">
                  <div class="child-header">
                    <span class="child-user">{{ child.username }}</span>
                    <span v-if="child.replyToUsername" class="child-reply-to">回复 {{ child.replyToUsername }}</span>
                    <span class="child-time">{{ formatDate(child.createdAt) }}</span>
                  </div>
                  <p class="child-text">{{ child.content }}</p>
                  <div class="child-footer">
                    <button class="comment-like" :class="{ liked: child.isLikedByMe }" @click="handleCommentLike(child)">
                      <svg width="12" height="12" viewBox="0 0 24 24" :fill="child.isLikedByMe ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                        <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                      </svg>
                      {{ child.likesCount || '' }}
                    </button>
                    <button class="comment-reply-btn" @click="startReply(comment, child)">回复</button>
                    <button v-if="child.isOwner" class="comment-delete-btn" @click="handleDeleteComment(child, comment)">删除</button>
                  </div>
                </div>
              </div>
              <button
                v-if="comment.childrenCount > comment.children.length"
                class="load-more-children"
                @click="loadMoreChildren(comment)"
              >
                查看更多 {{ comment.childrenCount - comment.children.length }} 条回复
              </button>
            </div>

            <!-- 回复输入框 -->
            <div class="reply-input-wrap" v-if="replyToComment === comment.id">
              <textarea
                v-model="replyContent"
                class="reply-textarea"
                :placeholder="replyToUser ? `回复 ${replyToUser}...` : '回复...'"
                rows="2"
                ref="replyInputRef"
              />
              <div class="reply-actions">
                <button class="comment-cancel" @click="cancelReply">取消</button>
                <button
                  class="comment-submit"
                  :disabled="!replyContent.trim() || submittingReply"
                  @click="submitReply(comment)"
                >
                  {{ submittingReply ? '发送中...' : '回复' }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 加载更多 -->
    <button
      v-if="comments.length < totalComments"
      class="load-more-btn"
      @click="loadMoreComments"
    >
      加载更多评论
    </button>
  </section>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { getTopLevelComments, getChildComments, createComment, toggleCommentLike, deleteComment } from '@tourist/api/comment'
import { getCultureComments } from '@tourist/api/culture'
import { useUserStore } from '../stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  travelogueId: {
    type: [String, Number],
    default: null
  },
  contentType: {
    type: String,
    default: 'travelogue'
  },
  contentId: {
    type: [String, Number],
    default: null
  },
  initialCommentCount: {
    type: Number,
    default: 0
  }
})

// 计算实际使用的内容ID
const actualContentId = computed(() => {
  return props.contentId || props.travelogueId
})

const emit = defineEmits(['update:commentCount'])

const userStore = useUserStore()
const comments = ref([])
const totalComments = ref(props.initialCommentCount)
const commentSort = ref('hot')
const newComment = ref('')
const commentFocused = ref(false)
const submittingComment = ref(false)

// 回复相关
const replyToComment = ref(null)
const replyToUser = ref(null)
const replyContent = ref('')
const submittingReply = ref(false)

const userInitial = computed(() => {
  return userStore.userInfo?.username?.charAt(0) || '?'
})

// 格式化日期
function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// 加载评论
async function loadComments() {
  try {
    let res
    if (props.contentType === 'culture') {
      res = await getCultureComments(actualContentId.value, { pageNum: 1, pageSize: 20, sort: commentSort.value })
    } else {
      res = await getTopLevelComments(actualContentId.value, { pageNum: 1, pageSize: 20, sort: commentSort.value })
    }
    comments.value = res.data?.rows || []
    totalComments.value = res.data?.total || 0
    emit('update:commentCount', totalComments.value)
  } catch (e) {
    console.error('加载评论失败', e)
  }
}

async function loadMoreComments() {
  const nextPage = Math.ceil(comments.value.length / 20) + 1
  try {
    let res
    if (props.contentType === 'culture') {
      res = await getCultureComments(actualContentId.value, { pageNum: nextPage, pageSize: 20, sort: commentSort.value })
    } else {
      res = await getTopLevelComments(actualContentId.value, { pageNum: nextPage, pageSize: 20, sort: commentSort.value })
    }
    comments.value = [...comments.value, ...(res.data?.rows || [])]
  } catch (e) {
    console.error('加载更多评论失败', e)
  }
}

async function loadMoreChildren(comment) {
  const nextPage = Math.ceil(comment.children.length / 10) + 1
  try {
    const res = await getChildComments(comment.id, { pageNum: nextPage, pageSize: 10 })
    comment.children = [...comment.children, ...(res.data?.rows || [])]
  } catch (e) {
    console.error('加载子评论失败', e)
  }
}

// 切换排序
function changeSort(sort) {
  commentSort.value = sort
  loadComments()
}

// 发表评论
async function submitComment() {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  submittingComment.value = true
  try {
    const commentData = {
      content: newComment.value.trim()
    }
    if (props.contentType === 'culture') {
      commentData.cultureId = parseInt(actualContentId.value)
      commentData.contentType = 'culture'
    } else {
      commentData.travelogueId = parseInt(actualContentId.value)
    }
    await createComment(commentData)
    newComment.value = ''
    commentFocused.value = false
    totalComments.value++
    await loadComments()
    ElMessage.success('评论成功')
  } catch (e) {
    ElMessage.error('评论失败')
  } finally {
    submittingComment.value = false
  }
}

function cancelComment() {
  newComment.value = ''
  commentFocused.value = false
}

// 回复
function startReply(comment, child) {
  replyToComment.value = comment.id
  replyToUser.value = child ? child.username : comment.username
  replyContent.value = ''
  nextTick(() => {
    document.querySelector('.reply-textarea')?.focus()
  })
}

function cancelReply() {
  replyToComment.value = null
  replyToUser.value = null
  replyContent.value = ''
}

async function submitReply(parentComment) {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  submittingReply.value = true
  try {
    const commentData = {
      parentId: parentComment.id,
      replyToUserId: parentComment.userId,
      content: replyContent.value.trim()
    }
    if (props.contentType === 'culture') {
      commentData.cultureId = parseInt(actualContentId.value)
      commentData.contentType = 'culture'
    } else {
      commentData.travelogueId = parseInt(actualContentId.value)
    }
    await createComment(commentData)
    replyContent.value = ''
    replyToComment.value = null
    totalComments.value++
    await loadComments()
    ElMessage.success('回复成功')
  } catch (e) {
    ElMessage.error('回复失败')
  } finally {
    submittingReply.value = false
  }
}

// 点赞评论
async function handleCommentLike(comment) {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await toggleCommentLike(comment.id)
    comment.isLikedByMe = res.data
    comment.likesCount = (comment.likesCount || 0) + (comment.isLikedByMe ? 1 : -1)
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

// 删除评论
async function handleDeleteComment(comment, parentComment) {
  try {
    await ElMessageBox.confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
    await deleteComment(comment.id)
    totalComments.value--
    if (parentComment) {
      parentComment.children = parentComment.children.filter(c => c.id !== comment.id)
      parentComment.childrenCount = (parentComment.childrenCount || 1) - 1
    } else {
      await loadComments()
    }
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 暴露方法给父组件
defineExpose({
  loadComments,
  totalComments
})

onMounted(() => {
  loadComments()
})
</script>

<style scoped>
.comment-section {
  padding: 32px;
  border-top: 8px solid var(--c-bg);
}

.comment-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 16px;
}

.comment-count {
  font-size: 16px;
  color: var(--c-text3);
  font-weight: 400;
}

.comment-input-wrap {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.comment-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  color: #fff;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.comment-input-box {
  flex: 1;
}

.comment-textarea, .reply-textarea {
  width: 100%;
  border: 1.5px solid var(--c-border);
  border-radius: 12px;
  padding: 12px 14px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: #fff;
  resize: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.comment-textarea:focus, .reply-textarea:focus {
  outline: none;
  border-color: var(--c-accent);
}

.comment-actions, .reply-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 10px;
}

.comment-cancel {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  padding: 6px 16px;
  border-radius: 8px;
  border: none;
  background: none;
  color: var(--c-text3);
  cursor: pointer;
}

.comment-submit {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  padding: 6px 20px;
  border-radius: 8px;
  border: none;
  background: var(--c-accent);
  color: #fff;
  cursor: pointer;
  transition: background 0.2s;
}

.comment-submit:hover { background: var(--c-accent2); }
.comment-submit:disabled { opacity: 0.5; cursor: not-allowed; }

.comment-sort {
  display: flex;
  gap: 8px;
  margin-bottom: 20px;
}

.sort-btn {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  padding: 6px 16px;
  border-radius: 8px;
  border: 1px solid var(--c-border);
  background: none;
  color: var(--c-text3);
  cursor: pointer;
  transition: all 0.2s;
}

.sort-btn.active {
  background: var(--c-text);
  color: #fff;
  border-color: var(--c-text);
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.comment-item {
  border-bottom: 1px solid var(--c-border);
  padding-bottom: 20px;
}

.comment-main {
  display: flex;
  gap: 12px;
}

.comment-body {
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.comment-user {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
}

.comment-time {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.comment-text {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
  margin-bottom: 8px;
}

.comment-footer {
  display: flex;
  align-items: center;
  gap: 16px;
}

.comment-like {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  padding: 2px 4px;
  transition: color 0.2s;
}

.comment-like.liked { color: #E87461; }

.comment-reply-btn, .comment-delete-btn {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  padding: 2px 4px;
}

.comment-reply-btn:hover { color: var(--c-accent2); }
.comment-delete-btn:hover { color: #E87461; }

/* 子评论 */
.child-comments {
  margin-top: 12px;
  padding: 12px;
  background: rgba(13,11,9,0.02);
  border-radius: 12px;
}

.child-comment {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.child-comment:last-child { margin-bottom: 0; }

.child-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e0d8d0, #c8bfb5);
  color: var(--c-text);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.child-body { flex: 1; }

.child-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
  flex-wrap: wrap;
}

.child-user {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
}

.child-reply-to {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.child-time {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
}

.child-text {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  line-height: 1.6;
  margin-bottom: 4px;
}

.child-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}

.load-more-children {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent2);
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px 0;
}

.reply-input-wrap {
  margin-top: 12px;
  padding: 12px;
  background: rgba(13,11,9,0.02);
  border-radius: 12px;
}

.load-more-btn {
  display: block;
  width: 100%;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-accent2);
  background: none;
  border: 1px solid var(--c-border);
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  margin-top: 20px;
  transition: all 0.2s;
}

.load-more-btn:hover {
  background: rgba(232,168,124,0.06);
  border-color: var(--c-accent);
}
</style>