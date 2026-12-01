<template>
  <div class="notification-setting-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-top">
        <button class="back-btn" @click="router.back()">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
        </button>
        <div class="head-label">
          <span class="label-line"></span>
          <span class="label-text">NOTIFICATION SETTINGS</span>
        </div>
      </div>
      <h1 class="page-title">{{ t('page.notificationSetting') }}</h1>
    </header>

    <!-- ═══ 设置内容 ═══ -->
    <div class="settings-content" v-loading="loading">
      <!-- 通知方式 -->
      <div class="settings-section">
        <h3 class="section-title">📱 {{ t('page.notificationSetting') }}</h3>
        <div class="settings-card">
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">站内通知</span>
              <span class="setting-desc">在网站内接收通知</span>
            </div>
            <el-switch v-model="settings.enableSystem" :disabled="true" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">桌面通知</span>
              <span class="setting-desc">浏览器桌面弹窗通知</span>
            </div>
            <el-switch v-model="settings.enableDesktop" @change="handleDesktopChange" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">邮件通知</span>
              <span class="setting-desc">通过邮件接收通知</span>
            </div>
            <el-switch v-model="settings.enableEmail" />
          </div>
        </div>
      </div>

      <!-- 通知类型 -->
      <div class="settings-section">
        <h3 class="section-title">📋 通知类型</h3>
        <p class="section-hint">关闭某类通知后，消息仍会静默存入通知中心（不会漏掉），只是不再实时弹窗提醒。</p>
        <div class="settings-card">
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">订单通知</span>
              <span class="setting-desc">订单状态变更、支付成功、退款通知</span>
            </div>
            <el-switch v-model="settings.enableOrder" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">会员通知</span>
              <span class="setting-desc">升级/降级/权益到期/积分变动</span>
            </div>
            <el-switch v-model="settings.enableMember" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">系统通知</span>
              <span class="setting-desc">系统维护、版本更新、安全提醒</span>
            </div>
            <el-switch v-model="settings.enableSystem" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">互动通知</span>
              <span class="setting-desc">评论、点赞、收藏、关注</span>
            </div>
            <el-switch v-model="settings.enableInteract" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">AI通知</span>
              <span class="setting-desc">AI行程生成、智能推荐完成</span>
            </div>
            <el-switch v-model="settings.enableAi" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">运营通知</span>
              <span class="setting-desc">活动推送、优惠券发放、限时特惠</span>
            </div>
            <el-switch v-model="settings.enableOperate" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">审核结果</span>
              <span class="setting-desc">游记、评价、评论的审核通过与驳回结果</span>
            </div>
            <el-switch v-model="settings.enableAudit" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">安全提醒</span>
              <span class="setting-desc">异地登录、密码变更等账号安全提醒</span>
            </div>
            <el-switch v-model="settings.enableSecurity" />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">内容动态</span>
              <span class="setting-desc">关注的用户发布新游记、收藏内容有新互动</span>
            </div>
            <el-switch v-model="settings.enableContent" />
          </div>
        </div>
      </div>

      <!-- 免打扰设置 -->
      <div class="settings-section">
        <h3 class="section-title">🌙 免打扰设置</h3>
        <div class="settings-card">
          <div class="setting-item">
            <div class="setting-info">
              <span class="setting-label">启用免打扰</span>
              <span class="setting-desc">在指定时段内不接收通知</span>
            </div>
            <el-switch v-model="settings.enableQuietHours" />
          </div>
          <div class="setting-item" v-if="settings.enableQuietHours">
            <div class="setting-info">
              <span class="setting-label">免打扰时段</span>
              <span class="setting-desc">设置免打扰的开始和结束时间</span>
            </div>
            <div class="time-picker">
              <el-time-picker
                v-model="quietHoursStart"
                format="HH:mm"
                placeholder="开始时间"
                :disabled="!settings.enableQuietHours"
              />
              <span class="time-separator">~</span>
              <el-time-picker
                v-model="quietHoursEnd"
                format="HH:mm"
                placeholder="结束时间"
                :disabled="!settings.enableQuietHours"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- 保存按钮 -->
      <div class="save-section">
        <button class="save-btn" @click="handleSave" :disabled="saving">
          {{ saving ? '保存中...' : '保存设置' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getNotificationSettings, updateNotificationSettings } from '@tourist/api/notification'
import { useUserStore } from '../stores/user'
import { useNotificationStore } from '../stores/notification'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
const loading = ref(false)
const saving = ref(false)

// 设置数据
const settings = ref({
  enableOrder: true,
  enableMember: true,
  enableSystem: true,
  enableInteract: true,
  enableOperate: false,
  enableAi: true,
  enableAudit: true,
  enableSecurity: true,
  enableContent: true,
  enableDesktop: false,
  enableEmail: false,
  enableQuietHours: true,
  quietHoursStart: '22:00',
  quietHoursEnd: '08:00'
})

// 时间选择器
const quietHoursStart = computed({
  get: () => {
    if (settings.value.quietHoursStart) {
      const [hours, minutes] = settings.value.quietHoursStart.split(':')
      const date = new Date()
      date.setHours(parseInt(hours), parseInt(minutes), 0)
      return date
    }
    return null
  },
  set: (val) => {
    if (val) {
      const hours = String(val.getHours()).padStart(2, '0')
      const minutes = String(val.getMinutes()).padStart(2, '0')
      settings.value.quietHoursStart = `${hours}:${minutes}`
    }
  }
})

const quietHoursEnd = computed({
  get: () => {
    if (settings.value.quietHoursEnd) {
      const [hours, minutes] = settings.value.quietHoursEnd.split(':')
      const date = new Date()
      date.setHours(parseInt(hours), parseInt(minutes), 0)
      return date
    }
    return null
  },
  set: (val) => {
    if (val) {
      const hours = String(val.getHours()).padStart(2, '0')
      const minutes = String(val.getMinutes()).padStart(2, '0')
      settings.value.quietHoursEnd = `${hours}:${minutes}`
    }
  }
})

// 桌面通知权限处理
async function handleDesktopChange(val) {
  if (val) {
    if (!('Notification' in window)) {
      ElMessage.warning('您的浏览器不支持桌面通知')
      settings.value.enableDesktop = false
      return
    }
    
    const permission = await Notification.requestPermission()
    if (permission !== 'granted') {
      ElMessage.warning('桌面通知权限被拒绝')
      settings.value.enableDesktop = false
    } else {
      ElMessage.success('桌面通知已开启，新站内通知将弹出提醒')
    }
  }
  // 关闭时同步撤销本地开关，避免继续弹窗
  notificationStore.setDesktopEnabled(settings.value.enableDesktop)
}

// 加载设置
async function loadSettings() {
  loading.value = true
  try {
    const res = await getNotificationSettings()
    if (res.data) {
      settings.value = {
        enableOrder: res.data.enableOrder === 1,
        enableMember: res.data.enableMember === 1,
        enableSystem: res.data.enableSystem === 1,
        enableInteract: res.data.enableInteract === 1,
        enableOperate: res.data.enableOperate === 1,
        enableAi: res.data.enableAi === 1,
        enableAudit: res.data.enableAudit !== 0,
        enableSecurity: res.data.enableSecurity !== 0,
        enableContent: res.data.enableContent !== 0,
        enableDesktop: res.data.enableDesktop === 1,
        enableEmail: res.data.enableEmail === 1,
        enableQuietHours: res.data.enableQuietHours === 1,
        quietHoursStart: res.data.quietHoursStart || '22:00',
        quietHoursEnd: res.data.quietHoursEnd || '08:00'
      }
      notificationStore.setDesktopEnabled(res.data.enableDesktop === 1)
    }
  } catch (e) {
    console.error('获取通知设置失败', e)
  } finally {
    loading.value = false
  }
}

// 保存设置
async function handleSave() {
  saving.value = true
  try {
    const data = {
      enableOrder: settings.value.enableOrder ? 1 : 0,
      enableMember: settings.value.enableMember ? 1 : 0,
      enableSystem: settings.value.enableSystem ? 1 : 0,
      enableInteract: settings.value.enableInteract ? 1 : 0,
      enableOperate: settings.value.enableOperate ? 1 : 0,
      enableAi: settings.value.enableAi ? 1 : 0,
      enableAudit: settings.value.enableAudit ? 1 : 0,
      enableSecurity: settings.value.enableSecurity ? 1 : 0,
      enableContent: settings.value.enableContent ? 1 : 0,
      enableDesktop: settings.value.enableDesktop ? 1 : 0,
      enableEmail: settings.value.enableEmail ? 1 : 0,
      enableQuietHours: settings.value.enableQuietHours ? 1 : 0,
      quietHoursStart: settings.value.quietHoursStart,
      quietHoursEnd: settings.value.quietHoursEnd
    }
    
    await updateNotificationSettings(data)
    notificationStore.setDesktopEnabled(settings.value.enableDesktop)
    ElMessage.success('设置已保存')
  } catch (e) {
    console.error('保存设置失败', e)
    ElMessage.error('保存失败，请重试')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadSettings()
})
</script>

<style scoped>
.notification-setting-page {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #4A4540;
  --c-text3: #8A8580;
  --c-primary: #C8553D;
  --c-primary-light: #E87461;
  --c-accent: #F28F3B;
  --c-border: rgba(0,0,0,0.06);
  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;
  --radius: 16px;
  --radius-sm: 10px;
  --radius-pill: 100px;
  
  background: var(--c-bg);
  min-height: 100vh;
  padding-bottom: 80px;
}

/* ═══ 页头 ═══ */
.page-head {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 24px 0;
  margin-bottom: 32px;
}

.head-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.back-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: rgba(0,0,0,0.05);
  color: var(--c-text);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(0,0,0,0.1);
}

.head-label {
  display: flex;
  align-items: center;
  gap: 10px;
}

.label-line {
  width: 32px;
  height: 2px;
  background: var(--c-primary);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.15em;
  color: var(--c-primary);
}

.page-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 32px);
  font-weight: 700;
  color: var(--c-text);
  margin: 0;
  line-height: 1.2;
}

/* ═══ 设置内容 ═══ */
.settings-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.settings-section {
  margin-bottom: 32px;
}

.section-hint {
  font-size: 13px;
  color: var(--c-text3, #9A9590);
  margin: -6px 0 14px;
  line-height: 1.6;
}

.section-title {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 600;
  color: var(--c-text);
  margin: 0 0 16px;
}

.settings-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  border: 1px solid var(--c-border);
  overflow: hidden;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--c-border);
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-info {
  flex: 1;
}

.setting-label {
  display: block;
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
}

.setting-desc {
  display: block;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.time-picker {
  display: flex;
  align-items: center;
  gap: 8px;
}

.time-separator {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
}

/* ═══ 保存按钮 ═══ */
.save-section {
  text-align: center;
  margin-top: 40px;
}

.save-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 200px;
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: #fff;
  background: var(--c-primary);
  border: none;
  padding: 14px 32px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 4px 16px rgba(200, 85, 61, 0.3);
}

.save-btn:hover {
  background: var(--c-primary-light);
  transform: translateY(-2px);
  box-shadow: 0 6px 24px rgba(200, 85, 61, 0.4);
}

.save-btn:disabled {
  background: var(--c-text3);
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

/* ═══ 响应式 ═══ */
@media (max-width: 640px) {
  .page-head {
    padding: 16px 16px 0;
  }
  
  .settings-content {
    padding: 0 16px;
  }
  
  .setting-item {
    padding: 14px 16px;
  }
  
  .time-picker {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
}
</style>
