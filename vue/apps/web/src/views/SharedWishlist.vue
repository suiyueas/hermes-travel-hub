<template>
  <div class="shared-page">
    <div class="shared-inner">
      <header class="shared-head">
        <router-link to="/" class="brand">旅迹 · 心愿单</router-link>
        <h1>{{ folder?.name || t('page.sharedWishlist') }}</h1>
        <p v-if="folder?.description">{{ folder.description }}</p>
        <div class="head-meta">
          <span class="visibility-badge">{{ visibilityLabel }}</span>
          <span v-if="folder?.createdAt">创建于 {{ formatDate(folder.createdAt) }}</span>
        </div>
      </header>

      <div v-loading="loading">
        <div v-if="error" class="shared-empty">
          <h2>{{ t('page.unavailable') }}</h2>
          <p>{{ error }}</p>
          <router-link to="/" class="home-link">返回首页</router-link>
        </div>

        <template v-else>
          <p class="item-count">共 {{ items.length }} 个心动目的地</p>
          <div class="shared-grid">
            <a
              v-for="item in items"
              :key="item.id"
              class="shared-card"
              :href="itemPath(item)"
              target="_blank"
            >
              <div class="card-cover" :style="firstImage(item) ? { backgroundImage: `url(${firstImage(item)})` } : {}">
                <span class="type-badge">{{ typeLabel(item.item_type) }}</span>
              </div>
              <div class="card-info">
                <h3>{{ item.item_name || `${typeLabel(item.item_type)} #${item.item_id}` }}</h3>
                <p v-if="item.note">「{{ item.note }}」</p>
              </div>
            </a>
          </div>
          <div v-if="!items.length" class="shared-empty">
            <h2>{{ t('page.emptyList') }}</h2>
            <p>主人还没有往里面添加目的地</p>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getSharedFolder } from '@tourist/api/favoriteFolder'
const { t } = useI18n()

const route = useRoute()
const loading = ref(true)
const folder = ref(null)
const items = ref([])
const error = ref('')

const visibilityLabel = computed(() => {
  const v = folder.value?.visibility
  return v === 'public' ? '公开分享' : v === 'friends' ? '好友可见' : '私密'
})

function typeLabel(type) {
  return { spot: '景点', food: '美食', culture: '文化' }[type] || '目的地'
}

function itemPath(item) {
  const prefix = { spot: '/spots/', food: '/foods/', culture: '/cultures/' }[item.item_type] || '/spots/'
  return prefix + item.item_id
}

function firstImage(item) {
  if (!item.item_images) return ''
  try {
    const parsed = JSON.parse(item.item_images)
    return Array.isArray(parsed) ? (parsed[0] || '') : ''
  } catch {
    return item.item_images.startsWith('http') ? item.item_images : ''
  }
}

function formatDate(val) {
  if (!val) return ''
  return String(val).slice(0, 10)
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getSharedFolder(route.params.token)
    folder.value = res.data?.folder || null
    items.value = res.data?.items || []
  } catch (e) {
    error.value = e?.message || '分享链接无效'
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.shared-page { min-height: 100vh; background: #F7F5F2; padding: 40px 20px 80px; }
.shared-inner { max-width: 1200px; margin: 0 auto; }
.shared-head { margin-bottom: 28px; }
.brand { display: inline-block; margin-bottom: 24px; color: #C8553D; font-size: 13px; letter-spacing: .08em; text-decoration: none; }
.shared-head h1 { margin: 0 0 8px; font-size: 32px; color: #1A1614; }
.shared-head p { margin: 0 0 12px; color: #5A5550; }
.head-meta { display: flex; align-items: center; gap: 12px; color: #9A9590; font-size: 12px; }
.visibility-badge { padding: 4px 10px; border-radius: 100px; background: #fff; color: #2A9D8F; border: 1px solid rgba(42,157,143,.25); }
.item-count { color: #5A5550; font-size: 14px; margin: 0 0 16px; }
.shared-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 18px; }
.shared-card { display: block; background: #fff; border-radius: 14px; overflow: hidden; text-decoration: none; color: inherit; border: 1px solid rgba(13,11,9,.06); transition: transform .2s, box-shadow .2s; }
.shared-card:hover { transform: translateY(-3px); box-shadow: 0 10px 28px rgba(0,0,0,.08); }
.card-cover { height: 150px; background: #e9e5df center/cover no-repeat; position: relative; }
.type-badge { position: absolute; left: 10px; top: 10px; padding: 3px 9px; border-radius: 100px; background: rgba(255,255,255,.9); font-size: 11px; color: #C8553D; }
.card-info { padding: 14px 16px 18px; }
.card-info h3 { margin: 0 0 6px; font-size: 15px; }
.card-info p { margin: 0; font-size: 12px; color: #8A817B; }
.shared-empty { padding: 60px 20px; text-align: center; color: #8A817B; }
.shared-empty h2 { color: #1A1614; font-size: 20px; }
.home-link { display: inline-block; margin-top: 12px; color: #C8553D; }
</style>
