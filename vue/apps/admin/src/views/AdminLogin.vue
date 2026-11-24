<template>
  <div class="admin-login">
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

          <div class="visual-text">
            <h1 class="visual-title">欢迎回来，<br/>管理员</h1>
            <p class="visual-desc">数据一目了然，运营尽在掌握</p>
          </div>

          <!-- 底部装饰数字 -->
          <div class="visual-stats">
            <div class="v-stat">
              <span class="v-stat-num">200+</span>
              <span class="v-stat-label">精选景点</span>
            </div>
            <div class="v-stat-divider" />
            <div class="v-stat">
              <span class="v-stat-num">ADMIN</span>
              <span class="v-stat-label">专属权限</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ═══ 右侧表单面板 ═══ -->
      <div class="auth-form-side">
        <div class="form-wrapper">
          <div class="form-panel">
            <div class="form-header">
              <span class="header-badge">管理后台</span>
              <h2>管理员登录</h2>
              <p>仅限管理员账号，非管理员将被拒绝访问</p>
            </div>

            <el-form
              ref="formRef"
              :model="form"
              :rules="rules"
              label-position="top"
              @submit.prevent="handleLogin"
            >
              <el-form-item label="用户名" prop="username">
                <el-input
                  v-model="form.username"
                  placeholder="请输入管理员账号"
                  size="large"
                  clearable
                  prefix-icon="User"
                />
              </el-form-item>

              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="form.password"
                  type="password"
                  placeholder="请输入密码"
                  size="large"
                  show-password
                  clearable
                  prefix-icon="Lock"
                  @keyup.enter="handleLogin"
                />
              </el-form-item>

              <el-form-item>
                <button
                  class="submit-btn"
                  type="button"
                  :disabled="loading"
                  @click="handleLogin"
                >
                  <span v-if="!loading">登 录</span>
                  <span v-else class="btn-loading">
                    <span class="spinner" />
                    登录中...
                  </span>
                </button>
              </el-form-item>
            </el-form>

            <div class="form-footer">
              仅限管理员使用 · <a :href="webUrl">返回用户端 →</a>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAdminAuthStore } from '../stores/adminAuth'

const router = useRouter()
const route = useRoute()
const adminStore = useAdminAuthStore()

const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 用户端地址（普通超链接，两端各自独立部署）
// 生产环境两端同源部署在 /，开发环境跑在 5173 端口（见 vite.config.js）
// 如需自定义，可建本地 .env.development 配置 VITE_WEB_URL（该文件已被 gitignore）
const webUrl = import.meta.env.VITE_WEB_URL
  || (import.meta.env.DEV ? 'http://localhost:5173/' : '/')

onMounted(() => {
  if (adminStore.isLoggedIn) {
    router.replace('/dashboard')
  }
})

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await adminStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/dashboard'
    router.replace(redirect)
  } catch (err) {
    // 拦截器已对接口错误弹过 toast；「非管理员账号」等本地校验在此提示
    if (err?.message && !err.response) {
      ElMessage.error(err.message)
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量（与用户端 Auth.vue 同一套 token，管理端主色为陶土红） */
/* ═══════════════════════════════════════════════════ */
.admin-login {
  --c-bg: #F7F5F2;
  --c-dark: #0D0B09;
  --c-surface: #FFFFFF;
  --c-text: #0D0B09;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #E87461;
  --c-primary: #C8553D;
  --c-primary-dark: #AC4630;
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
  background: radial-gradient(circle, rgba(200, 85, 61, 0.24) 0%, rgba(232, 116, 97, 0.07) 50%, transparent 70%);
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
/* 右侧表单面板 */
/* ═══════════════════════════════════════════════════ */
.auth-form-side {
  flex: 1;
  background: var(--c-surface);
  display: flex;
  flex-direction: column;
  padding: 40px 44px;
  overflow-y: auto;
}

.form-wrapper {
  flex: 1;
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-panel {
  width: 100%;
  animation: panelIn 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes panelIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

/* --- 表单头部 --- */
.form-header {
  margin-bottom: 28px;
}

.header-badge {
  display: inline-block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--c-primary);
  background: rgba(200, 85, 61, 0.08);
  border: 1px solid rgba(200, 85, 61, 0.16);
  border-radius: var(--radius-pill);
  padding: 4px 12px;
  margin-bottom: 14px;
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
  box-shadow: 0 0 0 1px rgba(200, 85, 61, 0.3);
}

.form-panel :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(200, 85, 61, 0.15);
}

.form-panel :deep(.el-input__inner) {
  font-family: var(--font-body);
  font-size: 14px;
}

.form-panel :deep(.el-input__prefix) {
  color: var(--c-text3);
}

/* --- 提交按钮 --- */
.submit-btn {
  width: 100%;
  height: 46px;
  border: none;
  border-radius: var(--radius-pill);
  background: var(--c-primary);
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
  background: var(--c-primary-dark);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(200, 85, 61, 0.28);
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
  color: var(--c-primary);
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
}

@media (max-width: 420px) {
  .admin-login {
    padding: 0;
  }

  .auth-card {
    border-radius: 0;
    min-height: 100vh;
  }
}
</style>