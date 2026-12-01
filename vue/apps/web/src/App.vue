<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import './assets/theme.css'
import { elderMode, applyElderMode } from './utils/theme'
import { useUserStore } from './stores/user'

onMounted(() => {
  applyElderMode(elderMode.value)
  // 登录后用服务端资料刷新本地缓存（头像/会员等级等在数据库变更后缓存会过期）
  const userStore = useUserStore()
  if (userStore.isLoggedIn) userStore.syncProfile()
})
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  /* 与 Layout.vue 保持同一套全局基调，避免不同路由下 body 底色/字体跳变 */
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  background-color: #FAF9F7;
}
</style>
