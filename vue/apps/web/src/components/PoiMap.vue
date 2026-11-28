<template>
  <div class="poi-map-wrap">
    <div ref="mapEl" class="poi-map" :style="{ height: height }" />
    <div v-if="!validPoints.length" class="map-empty">
      {{ emptyText }}
    </div>
    <div v-if="validPoints.length" class="map-summary">
      共 {{ validPoints.length }} 个点位<template v-if="clusterCount > 0"> · 聚合为 {{ clusterCount }} 组</template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

const props = defineProps({
  // [{ id, rawId, name, city, type, lat, lng }]
  points: { type: Array, default: () => [] },
  // 当前选中的点位 id，用于列表/地图双向联动
  activeId: { type: [String, Number], default: null },
  height: { type: String, default: '480px' },
  emptyText: { type: String, default: '当前筛选结果暂无坐标数据' }
})
const emit = defineEmits(['select'])

const mapEl = ref(null)
const clusterCount = ref(0)
let map = null
let markerLayer = null
let fittedSignature = ''

const COLORS = { spot: '#2A9D8F', food: '#F28F3B', culture: '#7B68EE' }
const ICONS = { spot: '🏔️', food: '🍜', culture: '🎭' }

const validPoints = computed(() => (props.points || []).filter(p =>
  p && Number.isFinite(Number(p.lat)) && Number.isFinite(Number(p.lng))
))

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, ch => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[ch]))
}

function makePinIcon(point) {
  const active = props.activeId !== null && String(props.activeId) === String(point.id)
  const color = COLORS[point.type] || '#C8553D'
  return L.divIcon({
    className: `poi-pin${active ? ' is-active' : ''}`,
    html: `<span style="--pin-color:${color}">${ICONS[point.type] || '📍'}</span>`,
    iconSize: active ? [36, 36] : [28, 28],
    iconAnchor: active ? [18, 18] : [14, 14],
    tooltipAnchor: [0, -16],
    zIndexOffset: active ? 1000 : 0
  })
}

function makeClusterIcon(count) {
  return L.divIcon({
    className: 'poi-cluster',
    html: `<span>${count}</span>`,
    iconSize: [38, 38],
    iconAnchor: [19, 19],
    tooltipAnchor: [0, -16]
  })
}

function drawMarkers() {
  if (!map) return
  if (markerLayer) {
    map.removeLayer(markerLayer)
    markerLayer = null
  }
  const points = validPoints.value
  clusterCount.value = 0
  if (!points.length) return

  markerLayer = L.layerGroup().addTo(map)

  // 按屏幕像素网格聚合，缩放后自动重新分组
  const buckets = new Map()
  for (const p of points) {
    const pos = map.latLngToContainerPoint([Number(p.lat), Number(p.lng)])
    const key = `${Math.floor(pos.x / 56)}:${Math.floor(pos.y / 56)}`
    if (!buckets.has(key)) buckets.set(key, [])
    buckets.get(key).push(p)
  }
  clusterCount.value = [...buckets.values()].filter(group => group.length > 1).length

  for (const group of buckets.values()) {
    if (group.length === 1) {
      const p = group[0]
      const marker = L.marker([Number(p.lat), Number(p.lng)], { icon: makePinIcon(p) }).addTo(markerLayer)
      const city = p.city ? ` · ${escapeHtml(p.city)}` : ''
      marker.bindTooltip(`<strong>${escapeHtml(p.name)}</strong>${city}`, { direction: 'top' })
      marker.on('click', () => emit('select', p))
    } else {
      const center = [
        group.reduce((sum, p) => sum + Number(p.lat), 0) / group.length,
        group.reduce((sum, p) => sum + Number(p.lng), 0) / group.length
      ]
      const marker = L.marker(center, { icon: makeClusterIcon(group.length) }).addTo(markerLayer)
      const names = group.slice(0, 5).map(p => escapeHtml(p.name)).join('、')
      marker.bindTooltip(`${group.length} 个点位：${names}${group.length > 5 ? '…' : ''}`, { direction: 'top' })
      // 点击聚合点放大到该组，逐步展开
      marker.on('click', () => {
        map.fitBounds(L.latLngBounds(group.map(p => [Number(p.lat), Number(p.lng)])).pad(0.35), { maxZoom: 16 })
      })
    }
  }
}

function fitToPoints() {
  const points = validPoints.value
  if (!map || !points.length) return
  const signature = points.map(p => `${p.id}:${p.lat}:${p.lng}`).join('|')
  if (signature === fittedSignature) return
  fittedSignature = signature
  map.fitBounds(L.latLngBounds(points.map(p => [Number(p.lat), Number(p.lng)])).pad(0.18), { maxZoom: 14 })
  nextTick(() => map.invalidateSize())
}

function onViewportChange() {
  drawMarkers()
}

watch(() => props.points, () => {
  fittedSignature = ''
  drawMarkers()
  fitToPoints()
})

watch(() => props.activeId, () => {
  drawMarkers()
  const target = validPoints.value.find(p => String(p.id) === String(props.activeId))
  if (target && map) map.panTo([Number(target.lat), Number(target.lng)], { animate: true })
})

onMounted(() => {
  map = L.map(mapEl.value, { scrollWheelZoom: true, zoomControl: true }).setView([35.8617, 104.1954], 4)
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
  }).addTo(map)
  map.on('moveend zoomend', onViewportChange)
  drawMarkers()
  fitToPoints()
})

onBeforeUnmount(() => {
  if (map) {
    map.off('moveend zoomend', onViewportChange)
    map.remove()
    map = null
    markerLayer = null
  }
})
</script>

<style scoped>
.poi-map-wrap {
  position: relative;
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid #e8e6e1;
  background: #eef2f0;
}
.poi-map { width: 100%; z-index: 0; }
.map-empty {
  position: absolute; inset: 0; z-index: 1;
  display: flex; align-items: center; justify-content: center;
  padding: 24px; text-align: center;
  background: rgba(250, 249, 246, .94); color: #8a8f8c; font-size: 14px;
}
.map-summary {
  position: absolute; left: 12px; bottom: 12px; z-index: 500;
  padding: 6px 10px; border-radius: 8px;
  background: rgba(255, 255, 255, .94); color: #555; font-size: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .08);
}
:deep(.poi-pin), :deep(.poi-cluster) { background: transparent; border: none; }
:deep(.poi-pin > span) {
  display: flex; align-items: center; justify-content: center;
  width: 28px; height: 28px; border-radius: 50%;
  background: var(--pin-color); border: 2px solid #fff;
  font-size: 15px; line-height: 1;
  box-shadow: 0 2px 6px rgba(0, 0, 0, .25);
  transition: transform .2s, box-shadow .2s;
}
:deep(.poi-pin.is-active > span) {
  width: 36px; height: 36px; font-size: 19px;
  box-shadow: 0 0 0 4px rgba(200, 85, 61, .25), 0 3px 10px rgba(0, 0, 0, .3);
}
:deep(.poi-cluster > span) {
  display: flex; align-items: center; justify-content: center;
  width: 38px; height: 38px; border-radius: 50%;
  background: #C8553D; color: #fff; font-weight: 700; font-size: 14px;
  border: 3px solid rgba(255, 255, 255, .9);
  box-shadow: 0 2px 10px rgba(0, 0, 0, .25);
}
</style>
