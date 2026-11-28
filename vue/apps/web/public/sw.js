/* 小理旅行 Service Worker：静态资源 + 已访问行程/收藏数据的离线缓存 */
const VERSION = 'xiaoli-v1'
const STATIC_CACHE = `${VERSION}-static`
const RUNTIME_CACHE = `${VERSION}-runtime`
const DATA_CACHE = `${VERSION}-data`
const CORE_ASSETS = ['/', '/index.html', '/manifest.json', '/icons/icon.svg']

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(STATIC_CACHE)
      .then(cache => cache.addAll(CORE_ASSETS).catch(() => undefined))
      .then(() => self.skipWaiting())
  )
})

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(key => !key.startsWith(VERSION)).map(key => caches.delete(key))))
      .then(() => self.clients.claim())
  )
})

function cacheResponse(cacheName, request, response) {
  if (!response || !response.ok) return
  const copy = response.clone()
  caches.open(cacheName).then(cache => cache.put(request, copy)).catch(() => undefined)
}

// 行程/收藏：网络优先，离线时用最近一次缓存
function networkFirstData(request) {
  return fetch(request)
    .then(response => { cacheResponse(DATA_CACHE, request, response); return response })
    .catch(() => caches.match(request).then(hit => hit || Response.error()))
}

// 页面导航：网络优先，离线回退到 SPA 入口（保证已访问路由可打开）
function networkFirstNavigation(request) {
  return fetch(request)
    .then(response => { cacheResponse(RUNTIME_CACHE, request, response); return response })
    .catch(() => caches.match(request).then(hit => hit || caches.match('/index.html')))
}

// 静态资源：缓存优先
function cacheFirstStatic(request) {
  return caches.match(request).then(hit => hit || fetch(request).then(response => {
    cacheResponse(STATIC_CACHE, request, response)
    return response
  }))
}

self.addEventListener('fetch', event => {
  const request = event.request
  if (request.method !== 'GET') return
  const url = new URL(request.url)
  if (url.origin !== self.location.origin) return

  if (url.pathname.startsWith('/api/trips') || url.pathname.startsWith('/api/favorites')) {
    event.respondWith(networkFirstData(request))
    return
  }
  if (request.mode === 'navigate') {
    event.respondWith(networkFirstNavigation(request))
    return
  }
  event.respondWith(cacheFirstStatic(request))
})
