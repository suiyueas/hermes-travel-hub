import { ref, onMounted, onUnmounted } from 'vue'

/** 两点距离（米），Haversine 公式 */
export function haversine(lat1, lng1, lat2, lng2) {
  const R = 6371000
  const toRad = deg => deg * (Math.PI / 180)
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

/** 一次性定位（用于「附近」筛选，不持续监听） */
export function getCurrentPosition(options = {}) {
  return new Promise((resolve, reject) => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      reject(new Error('当前浏览器不支持定位'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      position => resolve({ lat: position.coords.latitude, lng: position.coords.longitude }),
      error => reject(error),
      { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000, ...options }
    )
  })
}

/**
 * 位置感知服务 - 检测用户是否靠近景点
 * 用于旅途中的即时帮助推送
 */
export function useLocation() {
  const 当前位置 = ref(null)
  const 定位中 = ref(false)
  const 定位错误 = ref(null)
  let watchId = null

  /**
   * 开始监听用户位置
   */
  function startWatching() {
    if (!navigator.geolocation) {
      定位错误.value = '您的浏览器不支持地理定位'
      return
    }

    定位中.value = true
    定位错误.value = null

    watchId = navigator.geolocation.watchPosition(
      (position) => {
        当前位置.value = {
          lat: position.coords.latitude,
          lng: position.coords.longitude,
          accuracy: position.coords.accuracy,
          timestamp: position.timestamp
        }
        定位中.value = false
      },
      (error) => {
        定位中.value = false
        switch (error.code) {
          case error.PERMISSION_DENIED:
            定位错误.value = '请允许获取位置信息以使用旅途助手'
            break
          case error.POSITION_UNAVAILABLE:
            定位错误.value = '位置信息不可用'
            break
          case error.TIMEOUT:
            定位错误.value = '定位请求超时'
            break
          default:
            定位错误.value = '定位失败'
        }
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 30000
      }
    )
  }

  /**
   * 停止监听
   */
  function stopWatching() {
    if (watchId !== null) {
      navigator.geolocation.clearWatch(watchId)
      watchId = null
    }
  }

  /**
   * 计算两点之间的距离（单位：米）
   * 使用 Haversine 公式
   */
  function calculateDistance(lat1, lng1, lat2, lng2) {
    return haversine(lat1, lng1, lat2, lng2)
  }

  /**
   * 检查用户是否在某个景点附近
   * @param {number} lat 景点纬度
   * @param {number} lng 景点经度
   * @param {number} thresholdRadius 触发半径（米），默认 500 米
   * @returns {Object} { isNear, distance }
   */
  function checkProximity(lat, lng, thresholdRadius = 500) {
    if (!当前位置.value) return { isNear: false, distance: null }

    const distance = calculateDistance(
      当前位置.value.lat,
      当前位置.value.lng,
      lat,
      lng
    )

    return {
      isNear: distance <= thresholdRadius,
      distance: Math.round(distance)
    }
  }

  /**
   * 批量检查多个景点的接近状态
   * @param {Array} spots - 景点列表，每个包含 id, name, lat, lng
   * @param {number} thresholdRadius 触发半径（米）
   * @returns {Array} 接近的景点列表
   */
  function findNearbySpots(spots, thresholdRadius = 500) {
    if (!当前位置.value || !spots?.length) return []

    return spots
      .map(spot => {
        const { isNear, distance } = checkProximity(spot.lat, spot.lng, thresholdRadius)
        return { ...spot, isNear, distance }
      })
      .filter(spot => spot.isNear)
      .sort((a, b) => a.distance - b.distance)
  }

  onMounted(() => {
    startWatching()
  })

  onUnmounted(() => {
    stopWatching()
  })

  return {
    当前位置,
    定位中,
    定位错误,
    startWatching,
    stopWatching,
    calculateDistance,
    checkProximity,
    findNearbySpots
  }
}
