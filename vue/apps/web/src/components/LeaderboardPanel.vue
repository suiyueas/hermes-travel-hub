<template>
  <div class="leaderboard-panel">
    <div class="lb-toolbar">
      <div class="lb-type-tabs" v-if="showTypeTabs">
        <button
          v-for="t in CONTENT_TYPES"
          :key="t.key"
          class="lb-type-btn"
          :class="{ active: currentType === t.key }"
          @click="currentType = t.key; load()"
        >{{ t.label }}</button>
      </div>
      <select v-model="currentCity" class="lb-city-select" @change="load">
        <option value="">全部城市</option>
        <option v-for="city in cityOptions" :key="city" :value="city">{{ city }}</option>
      </select>
      <button class="lb-rule-help" @click="showRules = !showRules">
        {{ showRules ? '收起规则' : '规则说明' }}
      </button>
    </div>

    <div v-if="showRules" class="lb-rules">
      <div v-for="rule in LEADERBOARD_RULES" :key="rule.key" class="lb-rule-item">
        <span class="lb-rule-icon">{{ rule.icon }}</span>
        <div>
          <strong>{{ rule.label }}</strong>
          <span>{{ rule.desc }}</span>
        </div>
      </div>
      <p class="lb-rule-note">榜单为规则估算，非实时人流数据；评价均为审核通过内容。</p>
    </div>

    <div class="lb-rule-tabs">
      <button
        v-for="rule in LEADERBOARD_RULES"
        :key="rule.key"
        class="lb-rule-tab"
        :class="{ active: currentRule === rule.key }"
        :style="{ '--rule-color': rule.color }"
        @click="currentRule = rule.key; load()"
      >
        <span>{{ rule.icon }}</span> {{ rule.label }}
      </button>
    </div>

    <div v-if="loading" class="lb-loading">榜单加载中...</div>
    <div v-else-if="items.length" class="lb-list">
      <div
        v-for="(item, idx) in items"
        :key="item.id"
        class="lb-item"
        @click="goDetail(item)"
      >
        <span class="lb-rank" :class="{ 'top3': idx < 3 }">{{ idx + 1 }}</span>
        <img :src="getLeaderboardImage(item)" :alt="item.name" loading="lazy" />
        <div class="lb-info">
          <div class="lb-name">{{ item.name }}</div>
          <div class="lb-city">{{ item.city || '未知城市' }}</div>
          <div class="lb-tags">
            <span
              v-for="tag in item.tags || []"
              :key="tag"
              class="lb-tag"
              :style="getTagStyle(tag)"
            >{{ tag }}</span>
          </div>
        </div>
        <div class="lb-stats">
          <span v-if="item.rating" class="lb-rating">★ {{ Number(item.rating).toFixed(1) }}</span>
          <span class="lb-stat">{{ item.reviewCount || 0 }} 评价</span>
          <span class="lb-stat">{{ item.favoriteCount || 0 }} 收藏</span>
        </div>
      </div>
    </div>
    <div v-else class="lb-empty">当前条件下暂无榜单数据，换个城市或规则试试</div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getLeaderboard } from '@tourist/api/recommend'
import {
  LEADERBOARD_RULES, CONTENT_TYPES, getTagStyle, getLeaderboardImage
} from '../utils/leaderboard'

const props = defineProps({
  type: { type: String, default: 'spot' },
  city: { type: String, default: '' },
  category: { type: String, default: '' },
  sortBy: { type: String, default: '' },
  limit: { type: Number, default: 12 },
  showTypeTabs: { type: Boolean, default: true },
  cities: { type: Array, default: () => [] }
})

const router = useRouter()
const currentType = ref(props.type)
const currentCity = ref(props.city)
const currentRule = ref('local')
const showRules = ref(false)
const items = ref([])
const loading = ref(false)

const DEFAULT_CITIES = ['北京', '上海', '杭州', '成都', '重庆', '西安', '三亚', '丽江', '厦门', '广州', '南京', '苏州']
const cityOptions = computed(() => props.cities?.length ? props.cities : DEFAULT_CITIES)

let loadSeq = 0
async function load() {
  const seq = ++loadSeq
  loading.value = true
  try {
    const res = await getLeaderboard({
      contentType: currentType.value,
      city: currentCity.value,
      category: props.category,
      rule: currentRule.value,
      sortBy: props.sortBy,
      limit: props.limit
    })
    // 丢弃过期响应，避免快速切换时旧结果覆盖新结果
    if (seq !== loadSeq) return
    items.value = res.data || []
  } catch {
    if (seq === loadSeq) items.value = []
  } finally {
    if (seq === loadSeq) loading.value = false
  }
}

function goDetail(item) {
  const type = CONTENT_TYPES.find(t => t.key === currentType.value)
  router.push(`${type?.route || '/spots'}/${item.id}`)
}

watch(() => props.city, (val) => {
  currentCity.value = val
  load()
})
watch(() => props.type, (val) => {
  currentType.value = val
  load()
})
watch([() => props.category, () => props.sortBy], load)
onMounted(load)
</script>

<style scoped>
.leaderboard-panel { --lb-primary: #C8553D; }
.lb-toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.lb-type-tabs { display: inline-flex; gap: 2px; background: #fff; border: 1px solid rgba(0,0,0,.07); border-radius: 100px; padding: 3px; }
.lb-type-btn { font-size: 13px; padding: 5px 14px; border: none; background: none; border-radius: 100px; color: #9A9590; cursor: pointer; }
.lb-type-btn.active { background: var(--lb-primary); color: #fff; }
.lb-city-select { font-size: 13px; padding: 7px 12px; border: 1px solid rgba(0,0,0,.08); border-radius: 100px; background: #fff; color: #5A5550; outline: none; }
.lb-rule-help { margin-left: auto; font-size: 12px; color: var(--lb-primary); background: none; border: none; cursor: pointer; }
.lb-rule-help:hover { text-decoration: underline; }

.lb-rules { background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 14px; padding: 14px 16px; margin-bottom: 14px; }
.lb-rule-item { display: flex; gap: 10px; align-items: flex-start; margin-bottom: 8px; font-size: 13px; color: #5A5550; }
.lb-rule-icon { font-size: 16px; }
.lb-rule-item strong { color: #1A1614; margin-right: 8px; }
.lb-rule-note { margin: 4px 0 0; font-size: 12px; color: #B0A8A0; }

.lb-rule-tabs { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; }
.lb-rule-tab { display: inline-flex; align-items: center; gap: 4px; font-size: 13px; padding: 7px 14px; border-radius: 100px; border: 1.5px solid rgba(0,0,0,.08); background: #fff; color: #5A5550; cursor: pointer; transition: all .2s; }
.lb-rule-tab:hover { border-color: var(--rule-color); color: var(--rule-color); }
.lb-rule-tab.active { background: var(--rule-color); border-color: var(--rule-color); color: #fff; }

.lb-list { display: flex; flex-direction: column; gap: 10px; }
.lb-item { display: flex; align-items: center; gap: 12px; padding: 12px; background: #fff; border: 1px solid rgba(0,0,0,.05); border-radius: 14px; cursor: pointer; transition: box-shadow .2s, transform .2s; }
.lb-item:hover { transform: translateY(-2px); box-shadow: 0 8px 20px rgba(0,0,0,.07); }
.lb-rank { width: 26px; text-align: center; font-size: 15px; font-weight: 700; color: #B0A8A0; flex-shrink: 0; }
.lb-rank.top3 { color: var(--lb-primary); }
.lb-item img { width: 56px; height: 56px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.lb-info { flex: 1; min-width: 0; }
.lb-name { font-size: 15px; font-weight: 600; color: #1A1614; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lb-city { font-size: 12px; color: #9A9590; margin: 2px 0 6px; }
.lb-tags { display: flex; gap: 6px; flex-wrap: wrap; }
.lb-tag { font-size: 11px; padding: 2px 8px; border-radius: 100px; }
.lb-stats { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; flex-shrink: 0; }
.lb-rating { font-size: 14px; font-weight: 600; color: #F28F3B; }
.lb-stat { font-size: 12px; color: #9A9590; }
.lb-loading, .lb-empty { text-align: center; padding: 60px 0; color: #9A9590; font-size: 14px; }
</style>
