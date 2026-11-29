<template>
  <div class="fav-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-content">
        <div class="head-top">
          <button class="back-btn" @click="router.back()">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <polyline points="15 18 9 12 15 6"/>
            </svg>
          </button>
          <div class="head-label">
            <span class="label-line" />
            <span class="label-text">My Collection</span>
          </div>
        </div>
        <h1 class="page-title">{{ t('page.favorite') }}</h1>
        <p class="page-desc">你收藏的心动目的地，都在这里</p>
      </div>
      <div class="head-count" v-if="favorites.length">
        <span class="count-num">{{ favorites.length }}</span>
        <span class="count-label">个景点</span>
      </div>
    </header>

    <!-- ═══ 心愿单切换与管理 ═══ -->
    <div class="list-tabs">
      <button
        class="list-tab"
        :class="{ active: activeList === '' }"
        @click="filterByList('')"
      >
        全部
      </button>
      <button
        v-for="entry in allLists"
        :key="entry.name"
        class="list-tab"
        :class="{ active: activeList === entry.name }"
        @click="filterByList(entry.name)"
      >
        {{ entry.name }}
        <span class="tab-count">{{ getListCount(entry.name) }}</span>
      </button>
      <button class="list-tab new-list" @click="handleCreateFolder">+ 新建清单</button>
    </div>

    <div class="folder-tools" v-if="activeFolder">
      <button class="folder-tool-btn" @click="handleRenameFolder">重命名</button>
      <button class="folder-tool-btn danger" @click="handleDeleteFolder">删除清单</button>
      <label class="visibility-control">
        可见性
        <select :value="activeFolder.visibility" @change="handleVisibility($event)">
          <option value="private">私密</option>
          <option value="friends">好友可见</option>
          <option value="public">公开</option>
        </select>
      </label>
      <button
        v-if="activeFolder.shareToken && activeFolder.visibility !== 'private'"
        class="folder-tool-btn"
        @click="copyShareLink"
      >
        复制分享链接
      </button>
      <span class="folder-desc" v-if="activeFolder.description">{{ activeFolder.description }}</span>
    </div>

    <!-- ═══ 收藏网格 ═══ -->
    <div v-loading="loading" class="fav-grid" v-if="filteredFavorites.length > 0">
      <TransitionGroup name="card-in" appear>
        <div
          v-for="(fav, idx) in filteredFavorites"
          :key="fav.id"
          class="fav-card"
          :style="{ '--ci': idx }"
        >
          <!-- 图片区 -->
          <div class="card-visual" @click="goToDetail(fav)">
            <div
              class="card-img"
              :style="getItemImage(fav) ? { backgroundImage: `url(${getItemImage(fav)})` } : {}"
            >
              <div class="img-overlay" />

              <!-- 心形收藏按钮 -->
              <button class="heart-btn" @click.stop="handleRemove(fav)" title="取消收藏">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" stroke="none">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
              </button>

              <!-- 收藏夹名 -->
              <span class="list-badge" v-if="fav.listName">{{ fav.listName }}</span>
            </div>
          </div>

          <!-- 信息区 -->
          <div class="card-body">
            <h3 class="card-name" @click="goToDetail(fav)">
              {{ fav.itemName || `${getItemTypeLabel(fav.itemType)} #${fav.itemId}` }}
            </h3>

            <p class="card-location" v-if="fav.itemLocation">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
              </svg>
              {{ fav.itemLocation }}
            </p>

            <blockquote class="card-note" v-if="fav.note">
              「{{ fav.note }}」
            </blockquote>

            <div class="card-footer">
              <span class="card-time">{{ formatDate(fav.createdAt) }}</span>
              <select
                class="move-select"
                :value="fav.listName || '默认'"
                @change="handleMove(fav, $event)"
                title="移动到清单"
              >
                <option v-for="entry in allLists" :key="entry.name" :value="entry.name">{{ entry.name }}</option>
              </select>
            </div>
          </div>
        </div>
      </TransitionGroup>
    </div>

    <!-- ═══ 空状态 ═══ -->
    <div v-if="!loading && favorites.length === 0" class="empty-state">
      <div class="empty-icon">
        <svg width="56" height="56" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
          <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
        </svg>
      </div>
      <h3>还没有收藏</h3>
      <p>去发现心仪的景点，点亮你的旅行地图吧</p>
      <button class="empty-btn" @click="router.push('/spots')">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
        </svg>
        探索景点
      </button>
    </div>

    <!-- 筛选后无结果 -->
    <div v-if="!loading && favorites.length > 0 && filteredFavorites.length === 0" class="empty-state">
      <h3>该收藏夹暂无景点</h3>
      <p>切换到「全部」查看所有收藏</p>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getFavorites, removeFavorite, removeFavoriteItem } from '@tourist/api/favorite'
import {
  getFavoriteFolders, createFavoriteFolder, updateFavoriteFolder, deleteFavoriteFolder,
  setFolderVisibility, moveFavoriteToFolder
} from '@tourist/api/favoriteFolder'
import { ElMessage, ElMessageBox } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const favorites = ref([])
const folders = ref([])
const loading = ref(false)
const activeList = ref('')

// 清单列表：数据库清单 + 历史收藏中出现的名称 + 默认清单
const allLists = computed(() => {
  const names = new Set(folders.value.map(f => f.name))
  favorites.value.forEach(f => { if (f.listName) names.add(f.listName) })
  names.add('默认')
  return [...names].map(name => ({
    name,
    folder: folders.value.find(f => f.name === name) || null
  }))
})

const activeFolder = computed(() =>
  allLists.value.find(entry => entry.name === activeList.value)?.folder || null
)

// 按收藏夹筛选
const filteredFavorites = computed(() => {
  if (!activeList.value) return favorites.value
  return favorites.value.filter(f => f.listName === activeList.value)
})

function filterByList(name) {
  activeList.value = name
}

function getListCount(name) {
  return favorites.value.filter(f => f.listName === name).length
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const months = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']
  return `${months[d.getMonth()]} ${d.getDate()}, ${d.getFullYear()}`
}

async function loadAll() {
  loading.value = true
  try {
    const [favRes, folderRes] = await Promise.all([getFavorites(), getFavoriteFolders()])
    favorites.value = favRes.data || []
    folders.value = folderRes.data || []
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)

async function handleCreateFolder() {
  try {
    const { value } = await ElMessageBox.prompt('给新清单起个名字', '新建清单', {
      confirmButtonText: '创建', cancelButtonText: '取消', inputPlaceholder: '例如：国庆自驾'
    })
    if (!value?.trim()) return
    const res = await createFavoriteFolder({ name: value.trim(), description: '' })
    folders.value.push(res.data)
    activeList.value = res.data.name
    ElMessage.success('清单已创建')
  } catch { /* 用户取消 */ }
}

async function handleRenameFolder() {
  if (!activeFolder.value) return
  try {
    const { value } = await ElMessageBox.prompt('输入新的清单名称', '重命名清单', {
      confirmButtonText: '保存', cancelButtonText: '取消', inputValue: activeFolder.value.name
    })
    if (!value?.trim()) return
    const res = await updateFavoriteFolder(activeFolder.value.id, { name: value.trim() })
    const idx = folders.value.findIndex(f => f.id === res.data.id)
    if (idx >= 0) folders.value.splice(idx, 1, res.data)
    activeList.value = res.data.name
    ElMessage.success('已重命名')
  } catch { /* 用户取消 */ }
}

async function handleDeleteFolder() {
  if (!activeFolder.value) return
  try {
    await ElMessageBox.confirm(
      '删除后清单内的收藏会移回「默认」清单，不会丢失。确认删除？',
      '删除清单', { type: 'warning' }
    )
    await deleteFavoriteFolder(activeFolder.value.id)
    folders.value = folders.value.filter(f => f.id !== activeFolder.value.id)
    activeList.value = ''
    await loadAll()
    ElMessage.success('清单已删除')
  } catch { /* 用户取消 */ }
}

async function handleVisibility(event) {
  if (!activeFolder.value) return
  try {
    const visibility = event.target.value
    const res = await setFolderVisibility(activeFolder.value.id, visibility)
    const idx = folders.value.findIndex(f => f.id === res.data.id)
    if (idx >= 0) folders.value.splice(idx, 1, res.data)
    ElMessage.success(visibility === 'private' ? '已设为私密，分享链接失效' : '分享已开启')
  } catch (e) {
    ElMessage.error(e?.message || '设置失败')
    await loadAll()
  }
}

function copyShareLink() {
  if (!activeFolder.value?.shareToken) return
  const url = `${window.location.origin}/share/wishlist/${activeFolder.value.shareToken}`
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url).then(() => ElMessage.success('分享链接已复制'))
  } else {
    ElMessageBox.alert(url, '分享链接')
  }
}

async function handleMove(fav, event) {
  const listName = event.target.value
  try {
    await moveFavoriteToFolder(fav.id, listName)
    fav.listName = listName
    ElMessage.success(`已移动到「${listName}」`)
  } catch (e) {
    ElMessage.error(e?.message || '移动失败')
    await loadAll()
  }
}

// 获取项目类型标签
function getItemTypeLabel(itemType) {
  const labels = { spot: '景点', food: '美食', culture: '文化' }
  return labels[itemType] || '景点'
}

// 获取收藏项图片
function getItemImage(fav) {
  // 优先使用通用字段 itemImageList
  if (fav.itemImageList?.[0]) {
    return fav.itemImageList[0]
  }
  // 向后兼容：使用景点专用字段
  if (fav.spotImageList?.[0]) {
    return fav.spotImageList[0]
  }
  return null
}

// 跳转到详情页
function goToDetail(fav) {
  const id = fav.spotId || fav.itemId
  if (!id) return
  if (fav.itemType === 'food') {
    router.push(`/foods/${id}`)
  } else if (fav.itemType === 'culture') {
    router.push(`/cultures/${id}`)
  } else {
    router.push(`/spots/${id}`)
  }
}

async function handleRemove(fav) {
  try {
    if (fav.itemType === 'spot') {
      await removeFavorite(fav.spotId || fav.itemId)
    } else {
      await removeFavoriteItem(fav.itemType, fav.itemId)
    }
    favorites.value = favorites.value.filter(f => f.id !== fav.id)
    ElMessage.success('已取消收藏')
  } catch (e) {
    // 忽略
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 - 对齐首页规范 */
/* ═══════════════════════════════════════════════════ */
.fav-page {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #4A4540;
  --c-text3: #8A8580;
  --c-primary: #C8553D;
  --c-primary-light: #E87461;
  --c-accent: #F28F3B;
  --c-heart: #C8553D;
  --c-border: rgba(0,0,0,0.06);

  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  --radius: 16px;
  --radius-sm: 10px;
  --radius-pill: 100px;
  
  background: var(--c-bg);
  min-height: 100vh;
}

/* ═══════════════════════════════════════════════════ */
/* 页头 - 对齐首页布局 */
/* ═══════════════════════════════════════════════════ */
.page-head {
  max-width: 1200px;
  margin: 0 auto 32px;
  padding: 24px 24px 0;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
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
  margin-bottom: 0;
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
  margin-bottom: 6px;
  line-height: 1.2;
}

.page-desc {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 400;
  color: var(--c-text3);
  margin-top: 4px;
}

.head-count {
  text-align: center;
  flex-shrink: 0;
}

.count-num {
  display: block;
  font-family: var(--font-display);
  font-size: 36px;
  font-weight: 700;
  color: var(--c-primary);
  line-height: 1;
}

.count-label {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 收藏夹标签 - 对齐首页布局 */
/* ═══════════════════════════════════════════════════ */
.list-tabs {
  max-width: 1200px;
  margin: 0 auto 28px;
  padding: 0 24px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.list-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text2);
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  padding: 8px 18px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.list-tab:hover {
  border-color: rgba(200, 85, 61, 0.3);
  color: var(--c-primary);
  transform: translateY(-1px);
}

.list-tab.active {
  background: var(--c-primary);
  border-color: var(--c-primary);
  color: #fff;
}

.tab-count {
  font-size: 11px;
  font-weight: 600;
  opacity: 0.5;
}

.list-tab.active .tab-count {
  opacity: 0.7;
}

/* ═══════════════════════════════════════════════════ */
/* 网格 - 对齐首页布局 */
/* ═══════════════════════════════════════════════════ */
.fav-grid {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.card-in-enter-active {
  transition: all 0.5s cubic-bezier(0.16, 1, 0.3, 1);
  transition-delay: calc(var(--ci, 0) * 60ms);
}
.card-in-enter-from {
  opacity: 0;
  transform: translateY(16px);
}

/* ═══════════════════════════════════════════════════ */
/* 卡片 - 对齐首页样式 */
/* ═══════════════════════════════════════════════════ */
.fav-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  overflow: hidden;
  border: 1px solid var(--c-border);
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
  animation: cardFadeIn 0.5s cubic-bezier(0.16,1,0.3,1) both;
  animation-delay: calc(var(--ci, 0) * 0.07s);
}

.fav-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 40px rgba(0,0,0,0.1);
  border-color: rgba(200, 85, 61, 0.15);
}

@keyframes cardFadeIn { from{opacity:0;transform:translateY(16px)} to{opacity:1;transform:translateY(0)} }

/* 图片 - 对齐首页卡片 */
.card-visual {
  cursor: pointer;
}

.card-img {
  position: relative;
  height: 180px;
  background-color: #2a2520;
  background-size: cover;
  background-position: center;
  overflow: hidden;
  transition: transform 0.5s cubic-bezier(0.16,1,0.3,1);
}

.fav-card:hover .card-img {
  transform: scale(1.03);
}

.img-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(26, 22, 20, 0.4) 0%, transparent 50%);
  transition: opacity 0.3s;
}

/* 心形按钮 - 对齐首页样式 */
.heart-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255,255,255,0.85);
  backdrop-filter: blur(4px);
  border: none;
  color: var(--c-heart);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.heart-btn:hover {
  transform: scale(1.15);
  background: #fff;
  box-shadow: 0 4px 14px rgba(200, 85, 61, 0.25);
}

.heart-btn:active {
  transform: scale(0.95);
}

/* 收藏夹名 */
.list-badge {
  position: absolute;
  bottom: 10px;
  left: 10px;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  background: rgba(26, 22, 20, 0.6);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
}

/* 信息区 - 对齐首页卡片 */
.card-body {
  padding: 14px 16px 18px;
}

.card-name {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  color: var(--c-text);
  cursor: pointer;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s;
  line-height: 1.3;
}

.card-name:hover {
  color: var(--c-primary);
}

.card-location {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 8px;
}

.card-note {
  font-family: var(--font-body);
  font-size: 13px;
  font-style: italic;
  color: var(--c-text2);
  border-left: 2px solid var(--c-primary);
  padding: 6px 12px;
  margin: 0 0 10px;
  background: rgba(200, 85, 61, 0.04);
  border-radius: 0 6px 6px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-time {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 空状态 */
/* ═══════════════════════════════════════════════════ */
.empty-state {
  text-align: center;
  padding: 100px 20px;
}

.empty-icon {
  color: var(--c-text3);
  opacity: 0.25;
  margin-bottom: 20px;
}

.empty-state h3 {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 8px;
}

.empty-state p {
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
  font-weight: 300;
  margin-bottom: 32px;
}

.empty-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: var(--c-primary);
  border: none;
  padding: 12px 28px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 4px 16px rgba(0,0,0,0.1);
}

.empty-btn:hover {
  background: var(--c-primary-light);
  transform: translateY(-3px) scale(1.02);
  box-shadow: 0 8px 28px rgba(0,0,0,0.15);
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 - 对齐首页断点 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 900px) {
  .page-head { flex-direction: column; align-items: flex-start; gap: 16px; }
  .fav-grid { grid-template-columns: repeat(3, 1fr); gap: 16px; }
}

@media (max-width: 640px) {
  .page-head { padding: 16px 16px 0; }
  .list-tabs { padding: 0 16px; gap: 6px; }
  .list-tab { font-size: 12px; padding: 6px 14px; }
  .fav-grid { grid-template-columns: repeat(2, 1fr); gap: 12px; padding: 0 16px; }
  .card-img { height: 150px; }
  .heart-btn { opacity: 1; width: 28px; height: 28px; }
  .card-body { padding: 12px 14px 16px; }
  .card-name { font-size: 14px; }
}

/* ═══ 心愿单管理 ═══ */
.list-tab.new-list { border-style: dashed; color: #C8553D; }
.folder-tools {
  display: flex; flex-wrap: wrap; align-items: center; gap: 10px;
  margin: 0 0 18px; padding: 10px 14px; border-radius: 10px;
  background: rgba(255,255,255,.7); border: 1px solid rgba(13,11,9,.06);
}
.folder-tool-btn {
  padding: 5px 12px; border-radius: 100px; border: 1px solid rgba(13,11,9,.12);
  background: #fff; color: #5A5550; font-size: 12px; cursor: pointer;
}
.folder-tool-btn:hover { border-color: #C8553D; color: #C8553D; }
.folder-tool-btn.danger:hover { border-color: #C8553D; color: #C8553D; }
.visibility-control { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: #8A817B; }
.visibility-control select, .move-select {
  padding: 4px 8px; border-radius: 6px; border: 1px solid rgba(13,11,9,.12);
  background: #fff; color: #5A5550; font-size: 12px; cursor: pointer;
}
.folder-desc { font-size: 12px; color: #9A9590; }
.card-footer { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
</style>
