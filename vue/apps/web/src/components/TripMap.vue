<template>
  <div class="trip-map-wrap">
    <div ref="mapEl" class="trip-map" :style="{ height: height }" />
    <div v-if="!hasPoints" class="map-empty">
      行程中的景点暂无坐标数据，无法展示地图
    </div>
    <div class="map-legend" v-if="hasPoints">
      <span v-for="color in legend" :key="color.day" class="legend-item">
        <i :style="{ background: color.value }" />第 {{ color.day }} 天
      </span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

const props = defineProps({
  // [{ key, dayIdx, spotIdx, name, lat, lng, color }]
  points: { type: Array, default: () => [] },
  height: { type: String, default: '380px' }
})
const emit = defineEmits(['select'])

const mapEl = ref(null)
let map = null
let layerGroup = null

const validPoints = computed(() =>
  (props.points || []).filter(p => Number.isFinite(Number(p.lat)) && Number.isFinite(Number(p.lng)))
)
const hasPoints = computed(() => validPoints.value.length > 0)
const legend = computed(() => {
  const mapDays = new Map()
  for (const p of validPoints.value) {
    if (!mapDays.has(p.dayIdx)) mapDays.set(p.dayIdx, p.color || '#2A9D8F')
  }
  return [...mapDays.entries()].map(([day, value]) => ({ day: day + 1, value }))
})

function makeIcon(point) {
  return L.divIcon({
    className: 'trip-map-pin',
    html: `<span style="background:${point.color || '#2A9D8F'}">${point.dayIdx + 1}</span>`,
    iconSize: [26, 34],
    iconAnchor: [13, 34],
    tooltipAnchor: [0, -24]
  })
}

function draw() {
  if (!map) return
  if (layerGroup) {
    map.removeLayer(layerGroup)
    layerGroup = null
  }
  const points = validPoints.value
  if (!points.length) return

  layerGroup = L.layerGroup().addTo(map)

  // 按天分组连线，保证同一天的点位按顺序串联
  const byDay = new Map()
  for (const p of points) {
    if (!byDay.has(p.dayIdx)) byDay.set(p.dayIdx, [])
    byDay.get(p.dayIdx).push(p)
  }
  for (const [dayIdx, dayPoints] of byDay.entries()) {
    if (dayPoints.length > 1) {
      L.polyline(
        dayPoints.map(p => [Number(p.lat), Number(p.lng)]),
        { color: dayPoints[0].color || '#2A9D8F', weight: 3, opacity: 0.75, dashArray: '6 6' }
      ).addTo(layerGroup)
    }
    for (const p of dayPoints) {
      const marker = L.marker([Number(p.lat), Number(p.lng)], { icon: makeIcon(p) }).addTo(layerGroup)
      marker.bindTooltip(`第 ${dayIdx + 1} 天 · ${p.name}`, { direction: 'top' })
      marker.on('click', () => emit('select', p))
    }
  }

  const bounds = L.latLngBounds(points.map(p => [Number(p.lat), Number(p.lng)]))
  map.fitBounds(bounds.pad(0.18), { maxZoom: 15 })
  // 容器由隐藏变为可见时（例如折叠面板）需要重新计算尺寸
  nextTick(() => map.invalidateSize())
}

onMounted(() => {
  map = L.map(mapEl.value, { scrollWheelZoom: false, zoomControl: true }).setView([35.8617, 104.1954], 4)
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
  }).addTo(map)
  draw()
})

watch(() => props.points, draw, { deep: true })

onBeforeUnmount(() => {
  if (map) {
    map.remove()
    map = null
    layerGroup = null
  }
})
</script>

<style scoped>
.trip-map-wrap { position: relative; border-radius: 12px; overflow: hidden; border: 1px solid #e8e6e1; }
.trip-map { width: 100%; background: #eef2f0; z-index: 0; }
.map-empty {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  background: rgba(250, 249, 246, .92); color: #8a8f8c; font-size: 14px; z-index: 1;
}
.map-legend {
  position: absolute; left: 12px; bottom: 12px; z-index: 500;
  display: flex; flex-wrap: wrap; gap: 10px; padding: 6px 10px;
  background: rgba(255, 255, 255, .94); border-radius: 8px; font-size: 12px; color: #555;
  box-shadow: 0 2px 8px rgba(0, 0, 0, .08);
}
.legend-item { display: inline-flex; align-items: center; gap: 5px; }
.legend-item i { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
:deep(.trip-map-pin) { background: transparent; border: none; }
:deep(.trip-map-pin > span) {
  display: flex; align-items: center; justify-content: center;
  width: 26px; height: 26px; border-radius: 50%;
  color: #fff; font-weight: 700; font-size: 12px;
  border: 2px solid #fff; box-shadow: 0 2px 6px rgba(0, 0, 0, .25);
}
</style>
