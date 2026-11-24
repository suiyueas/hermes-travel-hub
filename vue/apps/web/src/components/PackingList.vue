<template>
  <div class="packing-list">
    <div class="packing-header">
      <h3 class="packing-title">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2"/><rect x="9" y="3" width="6" height="4" rx="1"/>
        </svg>
        打包清单
      </h3>
      <span class="packing-progress">{{ checkedCount }}/{{ totalCount }}</span>
    </div>

    <div class="weather-tip" v-if="weatherTip">
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>
      </svg>
      <span>{{ weatherTip }}</span>
    </div>

    <div class="packing-categories">
      <div
        v-for="cat in categories"
        :key="cat.name"
        class="packing-category"
      >
        <span class="cat-icon">{{ cat.icon }}</span>
        <span class="cat-name">{{ cat.name }}</span>
        <div class="cat-items">
          <label
            v-for="item in cat.items"
            :key="item"
            class="packing-item"
            :class="{ checked: isChecked(item) }"
          >
            <input type="checkbox" :checked="isChecked(item)" @change="toggle(item)" />
            <span class="check-mark" />
            <span class="item-text">{{ item }}</span>
          </label>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'

const props = defineProps({
  tripId: { type: [String, Number], required: true },
  days: { type: Number, default: 3 },
  tags: { type: Array, default: () => [] },
  weather: { type: Object, default: null }
})

const STORAGE_KEY = computed(() => `packing_${props.tripId}`)
const checkedItems = ref([])

onMounted(() => {
  const saved = localStorage.getItem(STORAGE_KEY.value)
  if (saved) {
    try { checkedItems.value = JSON.parse(saved) } catch {}
  }
})

watch(checkedItems, (val) => {
  localStorage.setItem(STORAGE_KEY.value, JSON.stringify(val))
}, { deep: true })

function isChecked(item) {
  return checkedItems.value.includes(item)
}

function toggle(item) {
  const idx = checkedItems.value.indexOf(item)
  if (idx >= 0) {
    checkedItems.value.splice(idx, 1)
  } else {
    checkedItems.value.push(item)
  }
}

const categories = computed(() => {
  const tagSet = new Set(props.tags)
  const weather = props.weather || {}
  const temp = weather.temperature ?? 22
  const weatherDesc = weather.weather || ''
  const result = []

  // 衣物 - 基于温度和景点类型精细推荐
  const clothes = ['内衣裤', '袜子', '睡衣', '换洗上衣', '换洗裤子']
  
  // 温度分层推荐
  if (temp <= 5) {
    clothes.push('羽绒服', '保暖内衣', '毛衣', '帽子', '手套', '暖宝宝')
  } else if (temp <= 15) {
    clothes.push('厚外套', '毛衣/卫衣', '围巾')
  } else if (temp <= 25) {
    clothes.push('薄外套/开衫')
  } else if (temp <= 30) {
    clothes.push('短袖', '短裤/裙子')
  } else {
    clothes.push('超薄透气衣', '短裤', '凉鞋')
  }
  
  // 景点类型补充
  if (tagSet.has('海边') || tagSet.has('潜水') || tagSet.has('海滩')) {
    clothes.push('泳衣', '沙滩裤', '人字拖')
  }
  if (tagSet.has('徒步') || tagSet.has('探险') || tagSet.has('登山')) {
    clothes.push('速干衣', '冲锋衣', '登山鞋')
  }
  if (tagSet.has('滑雪')) {
    clothes.push('滑雪服', '保暖内衣', '滑雪手套')
  }
  if (tagSet.has('古镇') || tagSet.has('历史古迹') || tagSet.has('寺庙')) {
    clothes.push('长裤/过膝裙（寺庙着装要求）')
  }
  if (tagSet.has('温泉')) {
    clothes.push('泳衣（温泉用）')
  }
  if (tagSet.has('漂流')) {
    clothes.push('速干衣', '可湿水鞋')
  }
  if (props.days > 4) clothes.push('便携洗衣液')
  result.push({ name: '衣物', icon: '👕', items: [...new Set(clothes)] })

  // 防护用品 - 基于天气和景点
  const protection = ['防晒霜']
  if (weatherDesc.includes('雨') || weatherDesc.includes('阵雨')) {
    protection.push('雨伞', '防水袋', '一次性雨衣')
  }
  if (tagSet.has('海边') || tagSet.has('自然风光') || tagSet.has('海滩')) {
    protection.push('遮阳帽', '墨镜', '晒后修复')
  }
  if (tagSet.has('徒步') || tagSet.has('探险') || tagSet.has('登山')) {
    protection.push('防蚊液', '创可贴', '云南白药')
  }
  if (temp > 32) {
    protection.push('降温喷雾', '清凉油', '电解质冲剂')
  }
  if (temp < 10) {
    protection.push('暖宝宝', '润唇膏')
  }
  if (tagSet.has('漂流') || tagSet.has('水上乐园')) {
    protection.push('防水手机袋')
  }
  result.push({ name: '防护用品', icon: '🧴', items: [...new Set(protection)] })

  // 电子设备
  const electronics = ['充电宝', '充电线', '耳机']
  if (tagSet.has('摄影') || tagSet.has('网红打卡')) {
    electronics.push('相机', '存储卡', '自拍杆')
  }
  if (tagSet.has('徒步') || tagSet.has('登山')) {
    electronics.push('运动手表', '头灯')
  }
  if (tagSet.has('潜水')) {
    electronics.push('防水相机/防水壳')
  }
  result.push({ name: '电子设备', icon: '📱', items: [...new Set(electronics)] })

  // 证件
  const documents = ['身份证', '学生证', '现金', '银行卡']
  if (tagSet.has('出境') || tagSet.has('出国')) {
    documents.push('护照', '签证', '机票行程单')
  }
  result.push({ name: '证件钱包', icon: '🪪', items: documents })

  // 其他
  const others = ['纸巾', '水杯', '常用药品（感冒药、肠胃药）']
  if (tagSet.has('温泉')) others.push('泳帽')
  if (tagSet.has('海边')) others.push('浮潜面镜', '沙滩巾')
  if (tagSet.has('潜水')) others.push('潜水袜')
  if (tagSet.has('滑雪')) others.push('滑雪镜')
  if (props.days > 3) others.push('洗衣液小样')
  if (weatherDesc.includes('干燥') || temp < 10) others.push('保湿喷雾')
  result.push({ name: '其他', icon: '🎒', items: [...new Set(others)] })

  return result
})

// 天气提示信息
const weatherTip = computed(() => {
  const weather = props.weather || {}
  const temp = weather.temperature ?? 22
  const weatherDesc = weather.weather || ''
  
  if (temp <= 5) return '气温极低，请做好保暖措施'
  if (temp <= 15) return '气温较低，建议多带保暖衣物'
  if (temp >= 35) return '高温天气，注意防暑降温'
  if (weatherDesc.includes('雨')) return '有降雨预报，记得带伞'
  if (weatherDesc.includes('雪')) return '有降雪预报，请穿防滑鞋'
  return ''
})

const totalCount = computed(() => {
  return categories.value.reduce((sum, cat) => sum + cat.items.length, 0)
})

const checkedCount = computed(() => {
  const allItems = categories.value.flatMap(cat => cat.items)
  return checkedItems.value.filter(item => allItems.includes(item)).length
})
</script>

<style scoped>
.packing-list {
  background: var(--c-surface, #fff);
  border-radius: 18px;
  padding: 28px;
  border: 1px solid var(--c-border, rgba(13, 11, 9, 0.06));
}

.packing-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.packing-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text, #1A1614);
  margin: 0;
}

.packing-progress {
  font-family: 'DM Sans', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: var(--c-accent, #D4856A);
  background: rgba(212, 133, 106, 0.1);
  padding: 4px 12px;
  border-radius: 100px;
}

.weather-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: rgba(74, 144, 217, 0.06);
  border: 1px solid rgba(74, 144, 217, 0.15);
  border-radius: 10px;
  margin-bottom: 20px;
}

.weather-tip svg {
  color: #4A90D9;
  flex-shrink: 0;
}

.weather-tip span {
  font-family: 'DM Sans', 'Noto Serif SC', sans-serif;
  font-size: 13px;
  color: #4A90D9;
  font-weight: 500;
}

.packing-categories {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.packing-category {
  display: grid;
  grid-template-columns: 24px 60px 1fr;
  align-items: start;
  gap: 10px;
}

.cat-icon {
  font-size: 18px;
  line-height: 1;
  margin-top: 2px;
}

.cat-name {
  font-family: 'DM Sans', sans-serif;
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text2, #5A5550);
  padding-top: 2px;
}

.cat-items {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.packing-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 100px;
  border: 1.5px solid rgba(13, 11, 9, 0.12);
  background: #fff;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}

.packing-item:hover {
  border-color: rgba(212, 133, 106, 0.3);
}

.packing-item.checked {
  border-color: rgba(90, 143, 106, 0.3);
  background: rgba(90, 143, 106, 0.06);
}

.packing-item input {
  display: none;
}

.check-mark {
  width: 16px;
  height: 16px;
  border-radius: 4px;
  border: 1.5px solid rgba(13, 11, 9, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.2s;
}

.packing-item.checked .check-mark {
  background: #5A8F6A;
  border-color: #5A8F6A;
}

.packing-item.checked .check-mark::after {
  content: '✓';
  font-size: 10px;
  color: #fff;
  font-weight: 700;
}

.item-text {
  font-family: 'DM Sans', 'Noto Serif SC', sans-serif;
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text, #1A1614);
  transition: all 0.2s;
}

.packing-item.checked .item-text {
  color: var(--c-text3, #9A9590);
  text-decoration: line-through;
}

@media (max-width: 640px) {
  .packing-category {
    grid-template-columns: 20px 50px 1fr;
    gap: 8px;
  }

  .cat-name {
    font-size: 12px;
  }

  .packing-item {
    padding: 5px 10px;
  }

  .item-text {
    font-size: 12px;
  }
}
</style>
