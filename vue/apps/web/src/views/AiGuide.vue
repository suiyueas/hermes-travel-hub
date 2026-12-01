<template>
  <div class="ai-guide-page">
    <div class="guide-container">
      <!-- 会话侧边栏 -->
      <aside class="guide-sidebar" :class="{ collapsed: sidebarCollapsed }">
        <div class="sidebar-header">
          <div class="sidebar-brand" v-if="!sidebarCollapsed">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
            </svg>
            <span>AI 导游</span>
          </div>
          <button class="sidebar-toggle" @click="sidebarCollapsed = !sidebarCollapsed">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <polyline v-if="sidebarCollapsed" points="9 18 15 12 9 6"/>
              <polyline v-else points="15 18 9 12 15 6"/>
            </svg>
          </button>
        </div>
        
        <div class="sidebar-body" v-if="!sidebarCollapsed">
          <button class="new-chat-btn" @click="startNewSession">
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
                <span class="session-time">{{ formatTime(s.updatedAt) }}</span>
              </div>
              <button class="session-delete" title="删除" @click.stop="deleteSession(s.id)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                </svg>
              </button>
            </div>
          </div>
          
          <div class="sidebar-empty" v-else>
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" stroke-linecap="round">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
            </svg>
            <p>暂无历史会话</p>
          </div>
        </div>
      </aside>

      <!-- 主聊天区 -->
      <div class="guide-main">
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

        <!-- 消息区 -->
        <div class="guide-messages" ref="messagesRef">
          <!-- 欢迎屏 -->
          <div class="welcome" v-if="messages.length === 0 && !streamingText">
            <div class="welcome-avatar">
              <div class="avatar-glow" />
              <div class="avatar-circle">
                <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
                  <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
                </svg>
              </div>
            </div>
            <h1 class="welcome-title">{{ t('page.helloIAm') }}<span class="ai-name">{{ currentPersona?.personaName || '小理导游' }}</span></h1>
            <p class="welcome-desc">{{ currentPersona?.greeting || '专注于文化讲解与历史问答，带你深入了解中华文明' }}</p>

            <div class="quick-grid">
              <button v-for="(q, idx) in quickQuestions" :key="idx" class="quick-card" @click="sendMessage(q.text)">
                <span class="qc-icon">{{ q.icon }}</span>
                <span class="qc-text">{{ q.text }}</span>
              </button>
            </div>
          </div>

          <!-- 消息列表 -->
          <div v-for="(msg, idx) in messages" :key="idx" class="msg" :class="msg.role">
            <div class="msg-avatar" :class="msg.role">
              <template v-if="msg.role === 'user'">你</template>
              <template v-else>
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <path d="M12 2L2 7l10 5 10-5-10-5z"/>
                </svg>
              </template>
            </div>
            <div class="msg-content">
              <span v-if="msg.role === 'assistant'" class="ai-generated-tag">AI 生成 · 关键信息请核实</span>
              <div class="msg-bubble" v-html="formatMessage(msg.content)"></div>
              <button v-if="msg.role === 'assistant'" class="speak-btn" @click="speakAnswer(msg.content)">
                🔊 {{ speakingIdx === idx ? '停止朗读' : '朗读回答' }}
              </button>
            </div>
          </div>

          <!-- 流式输出中 -->
          <div class="msg assistant" v-if="streamingText">
            <div class="msg-avatar assistant">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M12 2L2 7l10 5 10-5-10-5z"/>
              </svg>
            </div>
            <div class="msg-content">
              <div class="msg-bubble" v-html="formatMessage(streamingText)"></div>
            </div>
          </div>

          <!-- 加载中 -->
          <div class="msg assistant loading" v-if="streaming && !streamingText">
            <div class="msg-avatar assistant">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M12 2L2 7l10 5 10-5-10-5z"/>
              </svg>
            </div>
            <div class="msg-content">
              <div class="msg-bubble">
                <div class="typing-indicator">
                  <span></span><span></span><span></span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="guide-input">
          <div class="input-wrapper">
            <textarea
              v-model="inputText"
              placeholder="问我关于历史文化、景点故事、民俗传说..."
              @keydown.enter.exact.prevent="sendMessage()"
              @input="autoResize"
              rows="1"
              ref="inputRef"
            ></textarea>
            <button class="voice-btn" :class="{ listening: listening }" :title="speechRecognitionSupported ? '语音输入' : '当前浏览器不支持语音输入'" @click="toggleListening">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <rect x="9" y="2" width="6" height="12" rx="3"/><path d="M5 10a7 7 0 0 0 14 0"/><line x1="12" y1="17" x2="12" y2="22"/>
              </svg>
            </button>
            <button class="send-btn" @click="sendMessage()" :disabled="!inputText.trim() || streaming">
              <svg v-if="!streaming" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>
              </svg>
              <span v-else class="send-spinner" />
            </button>
          </div>
          <p class="input-hint">按 Enter 发送，Shift + Enter 换行</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, onMounted, nextTick } from 'vue'
import { streamRequest } from '../utils/sse'
import { renderCitations, logAnswerCitations } from '../utils/citations'
import { sanitizeHtml, escapeHtml } from '../utils/sanitize'
import { getPersonas, getMyPersona, setMyPersona } from '@tourist/api/persona'
import {
  speechRecognitionSupported, speak, stopSpeaking, startListening, stopListening
} from '../utils/speech'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const userStore = useUserStore()

// 状态
const sidebarCollapsed = ref(false)
const messagesRef = ref(null)
const inputRef = ref(null)
const inputText = ref('')
const messages = ref([])
const streaming = ref(false)
const streamingText = ref('')
const currentSessionId = ref(null)
const sessions = ref([])

// AI 人格
const personas = ref([])
const currentPersonaCode = ref('')
const currentPersona = ref(null)

// 语音导览
const listening = ref(false)
const speakingIdx = ref(null)
let recognition = null

let cancelStream = null

// 快捷问题
const quickQuestions = [
  { icon: '🏯', text: '介绍一下故宫的历史和建筑特色' },
  { icon: '🏛️', text: '中国四大名楼分别是哪些？有什么历史故事？' },
  { icon: '🎵', text: '中国十大古曲分别是哪些？背后有什么故事？' },
  { icon: '🐉', text: '中国传统龙文化的起源是什么？' },
  { icon: '🐉', text: '端午节的起源是什么？各地有哪些不同习俗？' },
  { icon: '🍚', text: '五谷是指哪五种粮食？与中国农耕文化有什么关系？' },
]

onMounted(() => {
  loadSessions()
  loadPersonas()
})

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

function speakAnswer(content) {
  if (speakingIdx.value !== null) {
    stopSpeaking()
    speakingIdx.value = null
    return
  }
  const text = String(content || '').replace(/<[^>]+>/g, '')
  if (speak(text)) speakingIdx.value = messages.value.findIndex(m => m.content === content)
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
  // 清空当前对话，让新人格的问候语与风格立即呈现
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

// 加载历史会话
async function loadSessions() {
  try {
    const res = await fetch('/api/guide/sessions', {
      headers: { 'Authorization': `Bearer ${userStore.token}` }
    })
    if (res.ok) {
      const data = await res.json()
      sessions.value = data.data || []
    }
  } catch (e) {
    sessions.value = []
  }
}

// 加载会话消息
async function loadSession(session) {
  currentSessionId.value = session.id
  try {
    const res = await fetch(`/api/guide/sessions/${session.id}/messages`, {
      headers: { 'Authorization': `Bearer ${userStore.token}` }
    })
    if (res.ok) {
      const data = await res.json()
      const msgs = data.data || []
      messages.value = msgs.map(m => ({
        role: m.role,
        content: m.content
      }))
      scrollToBottom()
    }
  } catch (e) {
    ElMessage.error('加载会话失败')
  }
}

// 新建会话
function startNewSession() {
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

// 删除会话
async function deleteSession(id) {
  try {
    await fetch(`/api/guide/sessions/${id}`, {
      method: 'DELETE',
      headers: { 'Authorization': `Bearer ${userStore.token}` }
    })
    sessions.value = sessions.value.filter(s => s.id !== id)
    if (currentSessionId.value === id) {
      startNewSession()
    }
    ElMessage.success('已删除')
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

// 发送消息
function sendMessage(text) {
  const content = text || inputText.value.trim()
  if (!content || streaming.value) return

  // 检查登录状态
  if (!userStore.token) {
    ElMessage.warning('请先登录后再使用 AI 导游功能')
    return
  }

  messages.value.push({ role: 'user', content })
  inputText.value = ''
  streamingText.value = ''
  streaming.value = true
  autoResize()
  scrollToBottom()

  // 使用数据库会话ID（如果已有）
  const convId = currentSessionId.value ? String(currentSessionId.value) : null

  cancelStream = streamRequest(
    '/api/guide/chat',
    { message: content, sessionId: convId },
    {
      token: userStore.token,
      onMessage: (data) => {
        // 检测是否收到会话ID
        try {
          const parsed = JSON.parse(data)
          if (parsed.sessionId) {
            currentSessionId.value = parsed.sessionId
            loadSessions()
            return
          }
          if (parsed.error) {
            // 后端返回错误，停止流式并显示错误信息
            messages.value.push({ role: 'assistant', content: parsed.error })
            streamingText.value = ''
            streaming.value = false
            if (cancelStream) {
              cancelStream()
              cancelStream = null
            }
            scrollToBottom()
            return
          }
          // 使用 'content' in parsed 而不是 parsed.content，避免空字符串被当作 falsy
          if ('content' in parsed) {
            streamingText.value += parsed.content
            scrollToBottom()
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
          // 记录本次回答引用的来源，便于统计与追溯
          logAnswerCitations(content, streamingText.value)
        }
        streamingText.value = ''
        streaming.value = false
        cancelStream = null
        scrollToBottom()
        if (currentSessionId.value) {
          loadSessions()
        }
      },
      onError: () => {
        // 如果 onMessage 已经处理了 error 事件，避免重复添加错误消息
        if (!streaming.value) return
        messages.value.push({ role: 'assistant', content: '抱歉，AI 暂时无法响应，请稍后再试。' })
        streamingText.value = ''
        streaming.value = false
        cancelStream = null
        scrollToBottom()
      }
    }
  )
}

// 工具函数
function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 120) + 'px'
}

// 消息格式化（支持富文本卡片）
function formatMessage(content) {
  if (!content) return ''
  
  // 先转义模型/用户原文，再生成受控标记，最后按白名单清洗
  const safe = escapeHtml(content)
  const withCitations = renderCitations(safe)

  return sanitizeHtml(
    withCitations
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\n/g, '<br>'),
    'inline'
  )
}

function formatTime(dateStr) {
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
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

.ai-guide-page {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #4A4540;
  --c-text3: #8A8580;
  --c-accent: #C8553D;
  --c-accent2: #E87461;
  --c-border: rgba(0,0,0,0.06);
  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;
  --radius: 16px;
  --radius-sm: 10px;
  --radius-pill: 100px;
  background: var(--c-bg);
  min-height: 100vh;
}

.guide-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  display: flex;
  gap: 20px;
  height: calc(100vh - 0px);
  min-height: 600px;
}

.guide-sidebar {
  width: 260px;
  flex-shrink: 0;
  background: var(--c-surface);
  border: 1px solid var(--c-border);
  border-radius: var(--radius);
  display: flex;
  flex-direction: column;
  transition: width 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  overflow: hidden;
}
.guide-sidebar.collapsed { width: 48px; }

.sidebar-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 16px 12px; flex-shrink: 0;
  border-radius: var(--radius) var(--radius) 0 0;
  background: var(--c-surface);
}
.sidebar-brand {
  display: flex; align-items: center; gap: 10px;
  font-family: var(--font-body); font-size: 13px; font-weight: 600;
  color: var(--c-text2); text-transform: uppercase; letter-spacing: 0.06em;
}
.sidebar-brand svg { color: var(--c-accent); }

.sidebar-toggle {
  background: none; border: none; color: var(--c-text3);
  cursor: pointer; padding: 4px; border-radius: 6px;
  transition: all 0.2s; display: flex; align-items: center;
}
.sidebar-toggle:hover { background: rgba(13,11,9,0.05); color: var(--c-text); }

.sidebar-body { flex: 1; overflow-y: auto; padding: 0 12px 12px; }

.new-chat-btn {
  display: flex; align-items: center; gap: 8px; width: 100%;
  padding: 10px 14px; border: 1.5px solid var(--c-border);
  border-radius: var(--radius-sm); background: var(--c-surface);
  font-family: var(--font-body); font-size: 13px; font-weight: 500;
  color: var(--c-text); cursor: pointer; transition: all 0.2s; margin-bottom: 12px;
}
.new-chat-btn:hover { border-color: rgba(200,85,61,0.3); background: rgba(200,85,61,0.04); }

.session-list { display: flex; flex-direction: column; gap: 4px; }

.session-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 12px; border-radius: var(--radius-sm);
  cursor: pointer; transition: all 0.2s;
}
.session-item:hover { background: rgba(13,11,9,0.04); }
.session-item.active { background: rgba(200,85,61,0.08); }

.session-info { flex: 1; min-width: 0; }
.session-title {
  display: block; font-family: var(--font-body); font-size: 13px;
  font-weight: 500; color: var(--c-text);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.session-time { font-family: var(--font-body); font-size: 11px; color: var(--c-text3); margin-top: 2px; }

.session-delete {
  background: none; border: none; color: var(--c-text3);
  cursor: pointer; padding: 4px; border-radius: 4px;
  opacity: 0; transition: all 0.2s;
}
.session-item:hover .session-delete { opacity: 1; }
.session-delete:hover { color: #E53E3E; background: rgba(229,62,62,0.08); }

.sidebar-empty {
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  padding: 40px 20px; color: var(--c-text3); text-align: center;
}
.sidebar-empty svg { opacity: 0.25; }
.sidebar-empty p { font-family: var(--font-body); font-size: 13px; }

.guide-main {
  flex: 1; display: flex; flex-direction: column; min-width: 0; background: var(--c-surface);
  border: 1px solid var(--c-border);
  border-radius: var(--radius);
  overflow: hidden;
}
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
.guide-messages {
  flex: 1; overflow-y: auto; padding: 32px; scroll-behavior: smooth;
}

.welcome {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  min-height: 60vh; text-align: center; padding: 40px 20px;
}
.welcome-avatar { position: relative; margin-bottom: 24px; }
.avatar-glow {
  position: absolute; inset: -8px;
  background: radial-gradient(circle, rgba(200,85,61,0.15) 0%, transparent 70%);
  border-radius: 50%; animation: pulse 2s ease-in-out infinite;
}
@keyframes pulse { 0%,100%{transform:scale(1);opacity:0.5} 50%{transform:scale(1.1);opacity:0.8} }

.avatar-circle {
  width: 72px; height: 72px;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  border-radius: 50%; display: flex; align-items: center; justify-content: center;
  color: #fff; position: relative; z-index: 1;
}
.welcome-title {
  font-family: var(--font-display); font-size: 28px; font-weight: 600;
  color: var(--c-text); margin-bottom: 8px;
}
.ai-name { color: var(--c-accent); }
.welcome-desc {
  font-family: var(--font-body); font-size: 16px; color: var(--c-text3);
  margin-bottom: 40px; max-width: 480px; line-height: 1.6;
}

.quick-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; max-width: 600px; width: 100%; }
.quick-card {
  display: flex; align-items: center; gap: 12px; padding: 16px;
  background: var(--c-surface); border: 1px solid var(--c-border);
  border-radius: var(--radius-sm); cursor: pointer; text-align: left; transition: all 0.2s;
}
.quick-card:hover { border-color: rgba(200,85,61,0.3); transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.06); }
.qc-icon { font-size: 24px; }
.qc-text { font-family: var(--font-body); font-size: 14px; color: var(--c-text2); line-height: 1.4; }

.msg { display: flex; gap: 12px; margin-bottom: 20px; max-width: 800px; }
.msg.user { margin-left: auto; flex-direction: row-reverse; }
.msg-avatar {
  width: 36px; height: 36px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 14px; font-weight: 600;
}
.msg-avatar.user { background: var(--c-text); color: #fff; }
.msg-avatar.assistant { background: linear-gradient(135deg, var(--c-accent), var(--c-accent2)); color: #fff; }
.msg-content { flex: 1; min-width: 0; }
.msg-bubble {
  padding: 14px 18px; border-radius: var(--radius);
  font-family: var(--font-body); font-size: 15px; line-height: 1.7; word-break: break-word;
}
.msg.user .msg-bubble { background: var(--c-text); color: #fff; border-bottom-right-radius: 4px; }
.msg.assistant .msg-bubble {
  background: var(--c-surface); color: var(--c-text);
  border-bottom-left-radius: 4px; box-shadow: 0 1px 4px rgba(0,0,0,0.04);
}

.typing-indicator { display: flex; gap: 4px; padding: 4px 0; }
.typing-indicator span { width: 8px; height: 8px; background: var(--c-text3); border-radius: 50%; animation: typing 1.4s infinite; }
.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }
@keyframes typing { 0%,60%,100%{transform:translateY(0)} 30%{transform:translateY(-8px)} }

.send-spinner {
  width: 18px; height: 18px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.inline-card {
  display: inline-flex; align-items: center; gap: 10px;
  padding: 8px 14px; background: var(--c-surface);
  border: 1px solid var(--c-border); border-radius: var(--radius-sm);
  cursor: pointer; transition: all 0.2s; margin: 4px 0;
}
.inline-card:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.08); }
.inline-card.spot-card { border-left: 3px solid #2A9D8F; }
.inline-card.food-card { border-left: 3px solid #E63946; }
.inline-card.culture-card { border-left: 3px solid #7B68EE; }
.card-icon { font-size: 20px; }
.card-info { display: flex; flex-direction: column; gap: 2px; }
.card-type { font-family: var(--font-body); font-size: 12px; color: var(--c-text3); }
.card-action { font-family: var(--font-body); font-size: 13px; font-weight: 600; color: var(--c-accent); }

.guide-input {
  padding: 16px 24px 24px; background: var(--c-surface); border-top: 1px solid var(--c-border);
  border-radius: 0 0 var(--radius) var(--radius);
}
.input-wrapper {
  display: flex; align-items: flex-end; gap: 12px;
  background: var(--c-bg); border: 1px solid var(--c-border);
  border-radius: var(--radius-sm); padding: 12px 16px; transition: border-color 0.2s;
}
.input-wrapper:focus-within { border-color: var(--c-accent); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.input-wrapper textarea {
  flex: 1; border: none; outline: none; background: none;
  font-family: var(--font-body); font-size: 15px; line-height: 1.5;
  resize: none; max-height: 120px; color: var(--c-text);
}
.input-wrapper textarea::placeholder { color: var(--c-text3); }

.send-btn {
  width: 40px; height: 40px; background: var(--c-accent); color: #fff;
  border: none; border-radius: var(--radius-sm);
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; flex-shrink: 0; transition: background 0.2s;
}
.send-btn:hover:not(:disabled) { background: var(--c-accent2); }
.send-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.input-hint { font-family: var(--font-body); font-size: 12px; color: var(--c-text3); text-align: center; margin-top: 8px; }

@media (max-width: 768px) {
  .guide-container {
    flex-direction: column;
    height: auto;
    min-height: 70vh;
  }
  .guide-sidebar {
    width: 100%;
    border-radius: var(--radius);
  }
  .guide-sidebar.collapsed { width: 100%; height: 48px; }
  .quick-grid { grid-template-columns: 1fr; }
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
