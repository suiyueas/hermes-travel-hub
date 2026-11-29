<template>
  <div class="auth-page">
    <div class="auth-card">
      <!-- ═══ 左侧视觉面板 ═══ -->
      <div class="auth-visual">
        <div class="visual-grain" aria-hidden="true" />
        <div class="visual-glow" aria-hidden="true" />
        <div class="visual-particles" aria-hidden="true">
          <span v-for="n in 6" :key="n" class="particle" :style="{ '--pi': n }" />
        </div>

        <div class="visual-content">
          <div class="visual-brand">
            <svg viewBox="0 0 28 28" fill="none">
              <circle cx="14" cy="14" r="13" stroke="currentColor" stroke-width="1.5"/>
              <path d="M9 18c0-2.761 2.239-5 5-5s5 2.239 5 5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
              <circle cx="14" cy="10" r="2.5" fill="currentColor"/>
            </svg>
            <span>小理旅行</span>
          </div>

          <Transition name="text-slide" mode="out-in">
            <div :key="isLogin ? 'login' : 'register'" class="visual-text">
              <h1 class="visual-title" v-if="isLogin" v-html="t('page.authVisualLogin')"></h1>
              <h1 class="visual-title" v-else v-html="t('page.authVisualRegister')"></h1>
              <p class="visual-desc" v-if="isLogin">AI 智能旅行助手，为你量身定制每一段旅程</p>
              <p class="visual-desc" v-else>加入我们，发现更多未知的美好目的地</p>
            </div>
          </Transition>

          <!-- 底部装饰数字 -->
          <div class="visual-stats">
            <div class="v-stat">
              <span class="v-stat-num">200+</span>
              <span class="v-stat-label">精选景点</span>
            </div>
            <div class="v-stat-divider" />
            <div class="v-stat">
              <span class="v-stat-num">AI</span>
              <span class="v-stat-label">智能推荐</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ═══ 右侧面板 ═══ -->
      <div class="auth-form-side">
        <!-- 切换标签 -->
        <div class="auth-tabs">
          <button
            class="auth-tab"
            :class="{ active: isLogin }"
            @click="switchTo('login')"
          >
            登录
          </button>
          <button
            class="auth-tab"
            :class="{ active: !isLogin }"
            @click="switchTo('register')"
          >
            注册
          </button>
          <span class="tab-indicator" :style="{ left: isLogin ? '0' : '50%' }" />
        </div>

        <!-- 表单区域 -->
        <div class="form-wrapper">
          <Transition :name="slideDirection" mode="out-in">
            <!-- 登录表单 -->
            <div v-if="isLogin" key="login" class="form-panel">
              <div class="form-header">
                <h2>{{ t('page.welcomeBack') }}</h2>
                <p>登录你的账号，继续探索</p>
              </div>

              <el-form
                ref="loginFormRef"
                :model="loginForm"
                :rules="loginRules"
                label-position="top"
                @submit.prevent="handleLogin"
              >
                <el-form-item label="用户名" prop="username">
                  <el-input
                    v-model="loginForm.username"
                    placeholder="请输入用户名"
                    size="large"
                    prefix-icon="User"
                  />
                </el-form-item>

                <el-form-item label="密码" prop="password">
                  <el-input
                    v-model="loginForm.password"
                    type="password"
                    placeholder="请输入密码"
                    size="large"
                    show-password
                    prefix-icon="Lock"
                  />
                </el-form-item>

                <el-form-item>
                  <button
                    class="submit-btn"
                    type="button"
                    :disabled="loginLoading"
                    @click="handleLogin"
                  >
                    <span v-if="!loginLoading">登 录</span>
                    <span v-else class="btn-loading">
                      <span class="spinner" />
                      登录中...
                    </span>
                  </button>
                </el-form-item>
              </el-form>

              <div class="form-footer">
                还没有账号？<a @click.prevent="switchTo('register')">立即注册</a>
              </div>
            </div>

            <!-- 注册表单 -->
            <div v-else key="register" class="form-panel">
              <div class="form-header">
                <h2>{{ t('page.createAccount') }}</h2>
                <p>注册后即可使用 AI 智能推荐</p>
              </div>

              <el-form
                ref="registerFormRef"
                :model="registerForm"
                :rules="registerRules"
                label-position="top"
                @submit.prevent="handleRegister"
              >
                <el-form-item label="用户名" prop="username">
                  <el-input
                    v-model="registerForm.username"
                    placeholder="请输入用户名"
                    size="large"
                    prefix-icon="User"
                  />
                </el-form-item>

                <div class="form-row">
                  <el-form-item label="邮箱" prop="email">
                    <el-input
                      v-model="registerForm.email"
                      placeholder="选填"
                      size="large"
                      prefix-icon="Message"
                    />
                  </el-form-item>
                  <el-form-item label="手机号" prop="phone">
                    <el-input
                      v-model="registerForm.phone"
                      placeholder="选填"
                      size="large"
                      prefix-icon="Phone"
                    />
                  </el-form-item>
                </div>

                <el-form-item label="密码" prop="password">
                  <el-input
                    v-model="registerForm.password"
                    type="password"
                    placeholder="请输入密码（至少 6 位）"
                    size="large"
                    show-password
                    prefix-icon="Lock"
                  />
                </el-form-item>

                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input
                    v-model="registerForm.confirmPassword"
                    type="password"
                    placeholder="请再次输入密码"
                    size="large"
                    show-password
                    prefix-icon="Lock"
                  />
                </el-form-item>

                <el-form-item>
                  <button
                    class="submit-btn"
                    type="button"
                    :disabled="registerLoading"
                    @click="handleRegister"
                  >
                    <span v-if="!registerLoading">注 册</span>
                    <span v-else class="btn-loading">
                      <span class="spinner" />
                      注册中...
                    </span>
                  </button>
                </el-form-item>
              </el-form>

              <div class="form-footer">
                已有账号？<a @click.prevent="switchTo('login')">立即登录</a>
              </div>
            </div>
          </Transition>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { register } from '@tourist/api/auth'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// --- 切换状态 ---
const isLogin = ref(true)
const slideDirection = ref('slide-left')

// 根据路由决定初始表单
onMounted(() => {
  if (route.path === '/register') {
    isLogin.value = false
  }
})

// 监听路由变化（用户手动切换 URL）
watch(() => route.path, (path) => {
  if (path === '/register' && isLogin.value) {
    slideDirection.value = 'slide-left'
    isLogin.value = false
  } else if (path === '/login' && !isLogin.value) {
    slideDirection.value = 'slide-right'
    isLogin.value = true
  }
})

function switchTo(mode) {
  if (mode === 'login' && !isLogin.value) {
    slideDirection.value = 'slide-right'
    isLogin.value = true
    router.replace('/login')
  } else if (mode === 'register' && isLogin.value) {
    slideDirection.value = 'slide-left'
    isLogin.value = false
    router.replace('/register')
  }
}

// --- 登录 ---
const loginFormRef = ref()
const loginLoading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return

  loginLoading.value = true
  try {
    await userStore.login(loginForm.username, loginForm.password)
    ElMessage.success('登录成功')
    // 管理端是独立应用（/admin/），有自己独立的登录态；管理员可从顶部菜单「管理后台」进入
    const redirect = route.query.redirect || '/'
    router.push(redirect)
  } catch (err) {
    // 错误已在拦截器中处理
  } finally {
    loginLoading.value = false
  }
}

// --- 注册 ---
const registerFormRef = ref()
const registerLoading = ref(false)

const registerForm = reactive({
  username: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度 3-50 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不少于 6 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }
  ]
}

async function handleRegister() {
  const valid = await registerFormRef.value?.validate().catch(() => false)
  if (!valid) return

  registerLoading.value = true
  try {
    const data = {
      username: registerForm.username,
      password: registerForm.password
    }
    if (registerForm.email) data.email = registerForm.email
    if (registerForm.phone) data.phone = registerForm.phone

    await register(data)
    ElMessage.success('注册成功，请登录')
    switchTo('login')
  } catch (err) {
    // 错误已在拦截器中处理
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 */
/* ═══════════════════════════════════════════════════ */
.auth-page {
  --c-bg: #F7F5F2;
  --c-dark: #0D0B09;
  --c-dark2: #1A1714;
  --c-surface: #FFFFFF;
  --c-text: #0D0B09;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #E8A87C;
  --c-accent2: #D4856A;
  --c-border: rgba(13, 11, 9, 0.08);

  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  --radius: 24px;
  --radius-sm: 14px;
  --radius-pill: 100px;

  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-bg);
  padding: 24px;
}

/* ═══════════════════════════════════════════════════ */
/* 双面板卡片 */
/* ═══════════════════════════════════════════════════ */
.auth-card {
  display: flex;
  width: 100%;
  max-width: 920px;
  min-height: 600px;
  border-radius: var(--radius);
  overflow: hidden;
  box-shadow:
    0 8px 60px rgba(13, 11, 9, 0.1),
    0 1px 4px rgba(13, 11, 9, 0.04);
  animation: cardIn 0.7s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes cardIn {
  from {
    opacity: 0;
    transform: translateY(32px) scale(0.97);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

/* ═══════════════════════════════════════════════════ */
/* 左侧视觉面板 */
/* ═══════════════════════════════════════════════════ */
.auth-visual {
  flex: 1;
  position: relative;
  background: var(--c-dark);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  padding: 48px;
}

.visual-grain {
  position: absolute;
  inset: 0;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 256 256' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='0.035'/%3E%3C/svg%3E");
  background-size: 128px 128px;
  pointer-events: none;
}

.visual-glow {
  position: absolute;
  top: 40%;
  left: 50%;
  width: 400px;
  height: 400px;
  transform: translate(-50%, -50%);
  background: radial-gradient(circle, rgba(232, 168, 124, 0.2) 0%, rgba(212, 133, 106, 0.06) 50%, transparent 70%);
  border-radius: 50%;
  animation: glowBreathe 5s ease-in-out infinite;
  pointer-events: none;
}

@keyframes glowBreathe {
  0%, 100% { transform: translate(-50%, -50%) scale(1); opacity: 0.7; }
  50% { transform: translate(-50%, -50%) scale(1.15); opacity: 1; }
}

/* 粒子 */
.visual-particles {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.particle {
  position: absolute;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--c-accent);
  opacity: 0.15;
  animation: particleFloat 8s ease-in-out infinite;
}

.particle:nth-child(1) { top: 20%; left: 15%; animation-delay: 0s; }
.particle:nth-child(2) { top: 70%; left: 80%; animation-delay: -1.5s; }
.particle:nth-child(3) { top: 40%; left: 65%; animation-delay: -3s; width: 3px; height: 3px; }
.particle:nth-child(4) { top: 80%; left: 25%; animation-delay: -4.5s; width: 5px; height: 5px; }
.particle:nth-child(5) { top: 15%; left: 75%; animation-delay: -6s; }
.particle:nth-child(6) { top: 60%; left: 40%; animation-delay: -2s; width: 3px; height: 3px; }

@keyframes particleFloat {
  0%, 100% { transform: translate(0, 0); opacity: 0.15; }
  25% { transform: translate(12px, -18px); opacity: 0.3; }
  50% { transform: translate(-8px, -30px); opacity: 0.1; }
  75% { transform: translate(15px, -12px); opacity: 0.25; }
}

.visual-content {
  position: relative;
  z-index: 1;
  text-align: center;
  max-width: 360px;
}

.visual-brand {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 48px;
  color: rgba(255, 255, 255, 0.45);
}

.visual-brand svg {
  width: 26px;
  height: 26px;
}

.visual-brand span {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 600;
}

/* 文字切换动效 */
.text-slide-enter-active,
.text-slide-leave-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.text-slide-enter-from {
  opacity: 0;
  transform: translateY(16px);
}

.text-slide-leave-to {
  opacity: 0;
  transform: translateY(-16px);
}

.visual-title {
  font-family: var(--font-display);
  font-size: clamp(28px, 4vw, 40px);
  font-weight: 600;
  color: #F5F0EB;
  line-height: 1.25;
  margin-bottom: 16px;
  letter-spacing: -0.01em;
}

.visual-desc {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 300;
  color: rgba(245, 240, 235, 0.4);
  line-height: 1.7;
}

/* 底部统计 */
.visual-stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  margin-top: 48px;
}

.v-stat {
  text-align: center;
}

.v-stat-num {
  display: block;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 600;
  color: #F5F0EB;
  line-height: 1.2;
}

.v-stat-label {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 400;
  color: rgba(245, 240, 235, 0.3);
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.v-stat-divider {
  width: 1px;
  height: 32px;
  background: rgba(255, 255, 255, 0.08);
}

/* ═══════════════════════════════════════════════════ */
/* 右侧面板 */
/* ═══════════════════════════════════════════════════ */
.auth-form-side {
  flex: 1;
  background: var(--c-surface);
  display: flex;
  flex-direction: column;
  padding: 40px 44px;
  overflow-y: auto;
}

/* --- 切换标签 --- */
.auth-tabs {
  display: flex;
  position: relative;
  background: var(--c-bg);
  border-radius: var(--radius-pill);
  padding: 4px;
  margin-bottom: 32px;
  flex-shrink: 0;
}

.auth-tab {
  flex: 1;
  position: relative;
  z-index: 2;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text3);
  background: none;
  border: none;
  padding: 10px 0;
  cursor: pointer;
  transition: color 0.3s;
  border-radius: var(--radius-pill);
}

.auth-tab.active {
  color: var(--c-text);
}

.tab-indicator {
  position: absolute;
  top: 4px;
  width: 50%;
  height: calc(100% - 8px);
  background: var(--c-surface);
  border-radius: var(--radius-pill);
  box-shadow: 0 1px 4px rgba(13, 11, 9, 0.06);
  transition: left 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
  z-index: 1;
}

/* --- 表单切换动效 --- */
.form-wrapper {
  flex: 1;
  position: relative;
  overflow: hidden;
}

.form-panel {
  width: 100%;
}

/* 向左滑（登录→注册） */
.slide-left-enter-active,
.slide-left-leave-active {
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
}
.slide-left-enter-from {
  opacity: 0;
  transform: translateX(40px);
}
.slide-left-leave-to {
  opacity: 0;
  transform: translateX(-40px);
}

/* 向右滑（注册→登录） */
.slide-right-enter-active,
.slide-right-leave-active {
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
}
.slide-right-enter-from {
  opacity: 0;
  transform: translateX(-40px);
}
.slide-right-leave-to {
  opacity: 0;
  transform: translateX(40px);
}

/* --- 表单头部 --- */
.form-header {
  margin-bottom: 28px;
}

.form-header h2 {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 6px;
}

.form-header p {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
  font-weight: 400;
}

/* --- Element Plus 覆盖 --- */
.form-panel :deep(.el-form-item__label) {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text2);
  padding-bottom: 5px;
}

.form-panel :deep(.el-input__wrapper) {
  border-radius: var(--radius-sm);
  box-shadow: 0 0 0 1px var(--c-border);
  padding: 4px 14px;
  transition: box-shadow 0.25s;
}

.form-panel :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(232, 168, 124, 0.3);
}

.form-panel :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(232, 168, 124, 0.15);
}

.form-panel :deep(.el-input__inner) {
  font-family: var(--font-body);
  font-size: 14px;
}

.form-panel :deep(.el-input__prefix) {
  color: var(--c-text3);
}

/* 并排输入行 */
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

/* --- 提交按钮 --- */
.submit-btn {
  width: 100%;
  height: 46px;
  border: none;
  border-radius: var(--radius-pill);
  background: var(--c-dark);
  color: #fff;
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  margin-top: 4px;
  letter-spacing: 0.04em;
}

.submit-btn:hover:not(:disabled) {
  background: #1a1714;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(13, 11, 9, 0.2);
}

.submit-btn:active:not(:disabled) {
  transform: translateY(0) scale(0.98);
}

.submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-loading {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.25);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* --- 底部链接 --- */
.form-footer {
  text-align: center;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
  margin-top: 20px;
}

.form-footer a {
  color: var(--c-accent2);
  text-decoration: none;
  font-weight: 600;
  cursor: pointer;
  transition: color 0.2s;
}

.form-footer a:hover {
  color: var(--c-accent);
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 768px) {
  .auth-card {
    flex-direction: column;
    max-width: 440px;
    min-height: auto;
  }

  .auth-visual {
    padding: 36px 24px;
    min-height: 220px;
  }

  .visual-brand {
    margin-bottom: 28px;
  }

  .visual-stats {
    margin-top: 28px;
  }

  .auth-form-side {
    padding: 28px 24px;
  }

  .form-header h2 {
    font-size: 24px;
  }

  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}

@media (max-width: 420px) {
  .auth-page {
    padding: 0;
  }

  .auth-card {
    border-radius: 0;
    min-height: 100vh;
  }
}
</style>
