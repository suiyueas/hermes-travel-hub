<template>
  <div class="ai-chat">
    <!-- ═══ 会话侧边栏 ═══ -->
    <aside class="chat-sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-header">
        <span class="sidebar-title" v-if="!sidebarCollapsed">历史会话</span>
        <button class="sidebar-toggle" @click="sidebarCollapsed = !sidebarCollapsed">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline v-if="sidebarCollapsed" points="9 18 15 12 9 6"/>
            <polyline v-else points="15 18 9 12 15 6"/>
          </svg>
        </button>
      </div>
      <div class="sidebar-body" v-if="!sidebarCollapsed">
        <button class="new-chat-btn" @click="startNewConversation">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          新对话
        </button>
        <div class="session-list" v-if="sessions.length > 0">
          <div
            v-for="s in sessions"
            :key="s.id"
            class="session-item"
            :class="{ active: s.id === currentSessionId }"
            @click="loadSession(s)"
          >
            <div class="session-info">
              <span class="session-title">{{ s.title || '新对话' }}</span>
              <span class="session-time">{{ formatSessionTime(s.updatedAt) }}</span>
            </div>
            <div class="session-actions">
              <button class="session-action-btn" title="重命名" @click.stop="startRename(s)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                </svg>
              </button>
              <button class="session-action-btn danger" title="删除" @click.stop="confirmDelete(s)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                </svg>
              </button>
            </div>
          </div>
        </div>
        <div class="sidebar-empty" v-else>
          <p>暂无历史会话</p>
        </div>
      </div>
    </aside>

    <!-- ═══ 消息区 ═══ -->
    <div class="chat-main">
    <!-- AI 人格选择 -->
    <div class="persona-bar">
      <span class="persona-label">AI 人格</span>
      <button
        v-for="p in personas"
        :key="p.personaCode"
        class="persona-chip"
        :class="{ active: currentPersonaCode === p.personaCode }"
        :title="p.speakingStyle"
        @click="selectPersona(p)"
      >{{ p.personaName }}</button>
      <span class="persona-greeting" v-if="currentPersona?.greeting">{{ currentPersona.greeting }}</span>
    </div>
    <div class="chat-messages" ref="messagesRef">
      <!-- 欢迎屏 -->
      <div class="welcome" v-if="messages.length === 0">
        <div class="welcome-avatar">
          <div class="avatar-glow" />
          <div class="avatar-circle">
            <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
            </svg>
          </div>
        </div>
        <h1 class="welcome-title">{{ t('page.helloIAm') }}<span class="ai-name">{{ currentPersona?.personaName || '小理' }}</span></h1>
        <p class="welcome-desc">{{ currentPersona?.greeting || '你的 AI 旅行顾问，告诉我你的想法，我来安排一切' }}</p>

        <div class="quick-grid">
          <button
            v-for="(q, idx) in quickQuestions"
            :key="q"
            class="quick-card"
            :style="{ '--qi': idx }"
            @click="sendMessage(q.text)"
          >
            <span class="qc-icon">{{ q.icon }}</span>
            <span class="qc-text">{{ q.text }}</span>
            <svg class="qc-arrow" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/>
            </svg>
          </button>
        </div>
      </div>

      <!-- 消息列表 -->
      <div
        v-for="(msg, idx) in messages"
        :key="idx"
        class="msg"
        :class="msg.role"
      >
        <div class="msg-avatar" :class="msg.role">
          <template v-if="msg.role === 'user'">你</template>
          <template v-else>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/>
            </svg>
          </template>
        </div>
        <div class="msg-bubble" :class="msg.role">
          <span v-if="msg.role === 'assistant'" class="ai-generated-tag">AI 生成 · 关键信息请核实</span>
          <div class="msg-text" v-html="formatMessage(msg.content)"></div>
          <button v-if="msg.role === 'assistant'" class="speak-btn" @click="speakAnswer(msg.content, idx)">
            🔊 {{ speakingIdx === idx ? '停止朗读' : '朗读回答' }}
          </button>
        </div>
      </div>

      <!-- 流式消息 -->
      <div class="msg assistant" v-if="streaming">
        <div class="msg-avatar assistant">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/>
          </svg>
        </div>
        <div class="msg-bubble assistant">
          <div class="msg-text">
            {{ streamingText }}<span class="typing-cursor" />
          </div>
        </div>
      </div>
    </div>

    <!-- ═══ 输入区 ═══ -->
    <div class="chat-input">
      <div class="input-wrap">
        <textarea
          ref="inputRef"
          v-model="inputText"
          placeholder="告诉小理，你想去哪？"
          rows="1"
          @keydown.enter.exact.prevent="sendMessage()"
          @input="autoResize"
        />
        <button class="voice-btn" :class="{ listening: listening }" :title="speechRecognitionSupported ? '语音输入' : '当前浏览器不支持语音输入'" @click="toggleListening">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <rect x="9" y="2" width="6" height="12" rx="3"/><path d="M5 10a7 7 0 0 0 14 0"/><line x1="12" y1="17" x2="12" y2="22"/>
          </svg>
        </button>
        <button
          class="send-btn"
          :disabled="!inputText.trim() || streaming"
          @click="sendMessage()"
        >
          <svg v-if="!streaming" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
            <line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>
          </svg>
          <span v-else class="send-spinner" />
        </button>
      </div>
      <p class="input-hint">按 Enter 发送，Shift + Enter 换行</p>
    </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, nextTick, onMounted } from 'vue'
import { streamRequest } from '../utils/sse'
import { renderCitations, logAnswerCitations } from '../utils/citations'
import { sanitizeHtml, escapeHtml } from '../utils/sanitize'
import { getPersonas, getMyPersona, setMyPersona } from '@tourist/api/persona'
import {
  speechRecognitionSupported, speak, stopSpeaking, startListening, stopListening
} from '../utils/speech'
import { useUserStore } from '../stores/user'
import { getSessions, getSessionMessages, renameSession, deleteSession } from '@tourist/api/session'
import { ElMessage, ElMessageBox } from 'element-plus'
const { t } = useI18n()

const userStore = useUserStore()
const messages = ref([])
const inputText = ref('')
const streaming = ref(false)
const streamingText = ref('')
const messagesRef = ref(null)
const inputRef = ref(null)

// 会话管理
const sessions = ref([])
const currentSessionId = ref(null)
const sidebarCollapsed = ref(false)
const sessionsLoading = ref(false)

// AI 人格
const personas = ref([])
const currentPersonaCode = ref('')
const currentPersona = ref(null)

const listening = ref(false)
const speakingIdx = ref(null)
let recognition = null

const quickQuestions = [
  { icon: '🏖️', text: '推荐国内热门景点' },
  { icon: '📅', text: '帮我规划3天旅行' },
  { icon: '👨‍👩‍👧', text: '适合亲子游的地方' },
  { icon: '💰', text: '预算2000能去哪' },
  { icon: '🌧️', text: '下雨了，附近有什么室内活动' },
  { icon: '🍜', text: '推荐附近的特色餐厅' },
  { icon: '📍', text: '附近有什么好玩的' },
  { icon: '🏥', text: '附近最近的医院在哪' },
]

// 消息格式化（来源引用 chip + 简单 markdown）
function formatMessage(text) {
  if (!text) return ''
  return sanitizeHtml(
    renderCitations(escapeHtml(text))
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\n/g, '<br>'),
    'inline'
  )
}

// 自动调整输入框高度
function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 120) + 'px'
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

let cancelStream = null

function sendMessage(text) {
  const content = text || inputText.value.trim()
  if (!content || streaming.value) return

  // 检测是否是位置相关查询
  const isNearbyQuery = content.includes('附近')
  if (isNearbyQuery) {
    navigator.geolocation?.getCurrentPosition(
      (pos) => {
        const { latitude, longitude } = pos.coords
        doSendMessage(`${content}（我的位置：${latitude.toFixed(4)}, ${longitude.toFixed(4)}）`)
      },
      () => {
        doSendMessage(content)
      },
      { timeout: 3000 }
    )
    return
  }
  doSendMessage(content)
}

function doSendMessage(content) {
  messages.value.push({ role: 'user', content: content.replace(/（我的位置：.*）$/, '') })
  inputText.value = ''
  streamingText.value = ''
  streaming.value = true
  autoResize()
  scrollToBottom()

  // 使用数据库会话ID（如果已有）
  const convId = currentSessionId.value ? String(currentSessionId.value) : null

  cancelStream = streamRequest(
    '/api/recommend/chat',
    { message: content, conversationId: convId },
    {
      token: userStore.token,
      onMessage: (data) => {
        // 检测是否收到会话ID
        try {
          const parsed = JSON.parse(data)
          if (parsed.type === 'session' && parsed.sessionId) {
            currentSessionId.value = parsed.sessionId
            loadSessions() // 刷新侧边栏
            return
          }
        } catch (e) {
          // 普通文本内容
        }
        streamingText.value += data
        scrollToBottom()
      },
      onDone: () => {
        if (streamingText.value) {
          messages.value.push({ role: 'assistant', content: streamingText.value })
          logAnswerCitations(content, streamingText.value)
        }
        streamingText.value = ''
        streaming.value = false
        cancelStream = null
        scrollToBottom()
        // 刷新会话列表以更新标题和时间
        if (currentSessionId.value) {
          loadSessions()
        }
      },
      onError: () => {
        messages.value.push({ role: 'assistant', content: '抱歉，AI 暂时无法响应，请稍后再试。' })
        streamingText.value = ''
        streaming.value = false
        cancelStream = null
        scrollToBottom()
      }
    }
  )
}

// ═══════════════════════════════════════════
// 会话管理
// ═══════════════════════════════════════════

async function loadSessions() {
  try {
    const res = await getSessions({ type: 'RECOMMEND', pageNum: 1, pageSize: 50 })
    sessions.value = res.data?.rows || []
  } catch (e) {
    // 忽略
  }
}

async function loadSession(session) {
  currentSessionId.value = session.id
  try {
    const res = await getSessionMessages(session.id)
    const msgs = res.data || []
    messages.value = msgs.map(m => ({
      role: m.role,
      content: m.content
    }))
    scrollToBottom()
  } catch (e) {
    ElMessage.error('加载会话失败')
  }
}

function startNewConversation() {
  currentSessionId.value = null
  messages.value = []
  streamingText.value = ''
  streaming.value = false
  if (cancelStream) {
    cancelStream()
    cancelStream = null
  }
  inputRef.value?.focus()
}

function formatSessionTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  return d.toLocaleDateString()
}

async function startRename(session) {
  try {
    const { value } = await ElMessageBox.prompt('请输入新名称', '重命名会话', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: session.title || '新对话'
    })
    if (value && value.trim()) {
      await renameSession(session.id, value.trim())
      ElMessage.success('重命名成功')
      loadSessions()
    }
  } catch (e) {
    // 取消
  }
}

async function confirmDelete(session) {
  try {
    await ElMessageBox.confirm('确定要删除该会话吗？删除后不可恢复。', '删除会话', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteSession(session.id)
    ElMessage.success('删除成功')
    if (currentSessionId.value === session.id) {
      startNewConversation()
    }
    loadSessions()
  } catch (e) {
    // 取消
  }
}

function toggleListening() {
  if (listening.value) {
    stopListening(recognition)
    listening.value = false
    return
  }
  if (!speechRecognitionSupported) {
    ElMessage.warning('当前浏览器不支持语音输入，请使用 Chrome 或 Edge')
    return
  }
  recognition = startListening((text) => {
    inputText.value = text
    sendMessage()
  }, () => { listening.value = false })
  if (recognition) listening.value = true
}

function speakAnswer(content, idx) {
  if (speakingIdx.value !== null) {
    stopSpeaking()
    speakingIdx.value = null
    return
  }
  const text = String(content || '').replace(/<[^>]+>/g, '')
  if (speak(text)) speakingIdx.value = idx
}

async function loadPersonas() {
  try {
    const [listRes, myRes] = await Promise.all([getPersonas(), getMyPersona()])
    // /list 曾返回裸数组，兼容 Result 包装与数组两种格式
    personas.value = Array.isArray(listRes) ? listRes : (listRes?.data || [])
    const mine = myRes.data
    currentPersona.value = mine
    currentPersonaCode.value = mine?.personaCode || ''
  } catch {
    personas.value = []
  }
}

async function selectPersona(persona) {
  currentPersona.value = persona
  currentPersonaCode.value = persona.personaCode
  messages.value = []
  currentSessionId.value = null
  if (!userStore.isLoggedIn) {
    ElMessage.info('登录后人格选择会保存到你的画像')
    return
  }
  try {
    await setMyPersona(persona.personaCode)
    ElMessage.success(`已切换为「${persona.personaName}」`)
  } catch {
    // 拦截器已提示
  }
}

onMounted(() => {
  inputRef.value?.focus()
  loadPersonas()
  // 如果有登录用户，加载会话列表
  if (userStore.token) {
    loadSessions()
  }
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,300;0,9..144,500;0,9..144,700;1,9..144,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 */
/* ═══════════════════════════════════════════════════ */
.ai-chat {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #D4856A;
  --c-accent2: #E8A87C;
  --c-border: rgba(13, 11, 9, 0.08);

  --font-display: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  --radius: 18px;
  --radius-sm: 12px;
  --radius-pill: 100px;

  display: flex;
  flex-direction: row;
  height: calc(100vh - 80px);
  background: var(--c-bg);
}

/* ═══════════════════════════════════════════════════ */
/* 侧边栏 */
/* ═══════════════════════════════════════════════════ */
.chat-sidebar {
  width: 260px;
  flex-shrink: 0;
  background: var(--c-surface);
  border-right: 1px solid var(--c-border);
  display: flex;
  flex-direction: column;
  transition: width 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  overflow: hidden;
}

.chat-sidebar.collapsed {
  width: 48px;
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 16px 12px;
  flex-shrink: 0;
}

.sidebar-title {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text2);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.sidebar-toggle {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  border-radius: 6px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
}

.sidebar-toggle:hover {
  background: rgba(13, 11, 9, 0.05);
  color: var(--c-text);
}

.sidebar-body {
  flex: 1;
  overflow-y: auto;
  padding: 0 12px 12px;
}

.new-chat-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 10px 14px;
  border: 1.5px solid var(--c-border);
  border-radius: var(--radius-sm);
  background: var(--c-surface);
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text);
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 12px;
}

.new-chat-btn:hover {
  border-color: rgba(212, 133, 106, 0.3);
  background: rgba(212, 133, 106, 0.04);
}

.session-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.session-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
}

.session-item:hover {
  background: rgba(13, 11, 9, 0.04);
}

.session-item.active {
  background: rgba(212, 133, 106, 0.08);
}

.session-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.session-title {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.session-time {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
}

.session-actions {
  display: none;
  gap: 2px;
  flex-shrink: 0;
}

.session-item:hover .session-actions {
  display: flex;
}

.session-action-btn {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
}

.session-action-btn:hover {
  background: rgba(13, 11, 9, 0.08);
  color: var(--c-text);
}

.session-action-btn.danger:hover {
  background: rgba(200, 80, 60, 0.1);
  color: #c8503c;
}

.sidebar-empty {
  text-align: center;
  padding: 24px 0;
}

.sidebar-empty p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 主聊天区 */
/* ═══════════════════════════════════════════════════ */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* ═══════════════════════════════════════════════════ */
/* 消息区 */
/* ═══════════════════════════════════════════════════ */
.persona-bar {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  padding: 10px 20px; border-bottom: 1px solid var(--c-border); background: rgba(200,85,61,.03);
}
.persona-label { font-size: 12px; font-weight: 600; color: var(--c-text3); white-space: nowrap; }
.ai-generated-tag { display: inline-block; margin-bottom: 6px; font-size: 11px; color: #9A9590; background: rgba(123,104,238,.08); border-radius: 100px; padding: 2px 10px; }
.voice-btn, .speak-btn { display: inline-flex; align-items: center; gap: 4px; padding: 6px 12px; border: 1px solid var(--c-border); border-radius: 100px; background: #fff; color: var(--c-text2); font-size: 12px; cursor: pointer; }
.voice-btn.listening { border-color: var(--c-accent); color: var(--c-accent); animation: voicePulse 1s infinite; }
.speak-btn { margin-top: 6px; }
@keyframes voicePulse { 50% { box-shadow: 0 0 0 4px rgba(200,85,61,.14); } }
.persona-chip {
  padding: 5px 12px; border-radius: 100px; border: 1px solid var(--c-border);
  background: #fff; color: var(--c-text2); font-size: 12px; cursor: pointer; transition: all .2s;
}
.persona-chip:hover { border-color: var(--c-accent); color: var(--c-accent); }
.persona-chip.active { background: var(--c-accent); border-color: var(--c-accent); color: #fff; }
.persona-greeting { margin-left: auto; font-size: 12px; color: var(--c-text3); max-width: 45%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 32px 24px;
  scroll-behavior: smooth;
}

.chat-messages::-webkit-scrollbar {
  width: 6px;
}

.chat-messages::-webkit-scrollbar-track {
  background: transparent;
}

.chat-messages::-webkit-scrollbar-thumb {
  background: rgba(13, 11, 9, 0.1);
  border-radius: 3px;
}

/* ═══════════════════════════════════════════════════ */
/* 欢迎屏 */
/* ═══════════════════════════════════════════════════ */
.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 60vh;
  text-align: center;
  animation: welcomeIn 0.8s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes welcomeIn {
  from {
    opacity: 0;
    transform: translateY(24px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.welcome-avatar {
  position: relative;
  margin-bottom: 28px;
}

.avatar-glow {
  position: absolute;
  inset: -12px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(212, 133, 106, 0.2) 0%, transparent 70%);
  animation: glowPulse 3s ease-in-out infinite;
}

@keyframes glowPulse {
  0%, 100% { transform: scale(1); opacity: 0.6; }
  50% { transform: scale(1.15); opacity: 1; }
}

.avatar-circle {
  position: relative;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  box-shadow: 0 8px 28px rgba(212, 133, 106, 0.3);
}

.welcome-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 34px);
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 10px;
  line-height: 1.3;
}

.ai-name {
  color: var(--c-accent);
  font-style: italic;
  margin-left: 4px;
}

.welcome-desc {
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
  margin-bottom: 40px;
  max-width: 360px;
}

/* 快捷问题 */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  max-width: 520px;
  width: 100%;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  text-align: left;
  transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  animation: cardIn 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(0.2s + var(--qi, 0) * 0.08s);
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(12px) scale(0.96);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.quick-card:hover {
  border-color: rgba(212, 133, 106, 0.3);
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(13, 11, 9, 0.06);
}

.qc-icon {
  font-size: 20px;
  flex-shrink: 0;
}

.qc-text {
  flex: 1;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text);
  line-height: 1.4;
}

.qc-arrow {
  flex-shrink: 0;
  color: var(--c-text3);
  opacity: 0;
  transform: translateX(-4px);
  transition: all 0.25s;
}

.quick-card:hover .qc-arrow {
  opacity: 1;
  transform: translateX(0);
  color: var(--c-accent);
}

/* ═══════════════════════════════════════════════════ */
/* 消息气泡 */
/* ═══════════════════════════════════════════════════ */
.msg {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
  animation: msgIn 0.4s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes msgIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.msg.user {
  flex-direction: row-reverse;
}

.msg-avatar {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
}

.msg-avatar.user {
  background: #f0ece8;
  color: var(--c-text);
  border: 1px solid rgba(13, 11, 9, 0.08);
}

.msg-avatar.assistant {
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  color: #fff;
  box-shadow: 0 4px 12px rgba(212, 133, 106, 0.25);
}

.msg-bubble {
  max-width: 80%;
  padding: 14px 18px;
  line-height: 1.7;
  font-family: var(--font-body);
  font-size: 14.5px;
}

.msg-bubble.user {
  background: var(--c-text);
  color: #f5f0eb;
  border-radius: 18px 18px 4px 18px;
}

.msg-bubble.assistant {
  background: var(--c-surface);
  color: var(--c-text);
  border: 1px solid var(--c-border);
  border-radius: 18px 18px 18px 4px;
  box-shadow: 0 1px 4px rgba(13, 11, 9, 0.03);
}

.msg-text {
  white-space: pre-wrap;
  word-break: break-word;
}

.msg-text :deep(strong) {
  font-weight: 600;
  color: var(--c-accent);
}

/* 打字光标 */
.typing-cursor {
  display: inline-block;
  width: 2px;
  height: 16px;
  background: var(--c-accent);
  margin-left: 2px;
  vertical-align: text-bottom;
  animation: cursorBlink 0.8s ease-in-out infinite;
}

@keyframes cursorBlink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

/* ═══════════════════════════════════════════════════ */
/* 输入区 */
/* ═══════════════════════════════════════════════════ */
.chat-input {
  padding: 16px 24px 20px;
  background: var(--c-bg);
  border-top: 1px solid var(--c-border);
}

.input-wrap {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  max-width: 720px;
  margin: 0 auto;
  background: var(--c-surface);
  border: 1.5px solid rgba(13, 11, 9, 0.12);
  border-radius: var(--radius);
  padding: 10px 10px 10px 18px;
  transition: border-color 0.25s, box-shadow 0.25s;
}

.input-wrap:focus-within {
  border-color: rgba(212, 133, 106, 0.4);
  box-shadow: 0 0 0 3px rgba(212, 133, 106, 0.08);
}

.input-wrap textarea {
  flex: 1;
  border: none;
  outline: none;
  background: none;
  font-family: var(--font-body);
  font-size: 14.5px;
  color: var(--c-text);
  resize: none;
  line-height: 1.5;
  max-height: 120px;
  padding: 4px 0;
}

.input-wrap textarea::placeholder {
  color: var(--c-text3);
}

.send-btn {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  border: none;
  background: var(--c-text);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.send-btn:hover:not(:disabled) {
  background: #2a2520;
  transform: scale(1.06);
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}

.send-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.send-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.input-hint {
  text-align: center;
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
  margin-top: 8px;
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 640px) {
  .chat-sidebar {
    width: 48px;
  }

  .chat-sidebar .sidebar-header,
  .chat-sidebar .sidebar-body {
    display: none;
  }

  .chat-sidebar.collapsed {
    display: none;
  }

  .chat-messages {
    padding: 20px 16px;
  }

  .quick-grid {
    grid-template-columns: 1fr;
    max-width: 320px;
  }

  .msg-bubble {
    max-width: 88%;
    padding: 12px 14px;
    font-size: 14px;
  }

  .chat-input {
    padding: 12px 16px 16px;
  }

  .input-wrap {
    padding: 8px 8px 8px 14px;
  }

  .send-btn {
    width: 36px;
    height: 36px;
  }
}

/* 来源引用 chip（v-html 注入，需 deep） */
:deep(.citation-chip) {
  display: inline-flex; align-items: center; gap: 3px;
  margin: 0 3px; padding: 2px 9px; border-radius: 100px;
  background: rgba(200, 85, 61, .1); color: #C8553D;
  font-size: 11px; line-height: 1.6; text-decoration: none;
  border: 1px solid rgba(200, 85, 61, .18); white-space: nowrap;
}
:deep(.citation-chip:hover) { background: #C8553D; color: #fff; }
</style>
