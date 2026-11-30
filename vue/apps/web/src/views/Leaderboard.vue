<template>
  <div class="leaderboard-page">
    <header class="lb-hero">
      <div class="lb-hero-inner">
        <span class="lb-eyebrow">RANKING · 真实数据榜单</span>
        <h1 class="lb-title">旅行榜单</h1>
        <p class="lb-subtitle">
          基于评分、点评数与收藏行为的可解释榜单。切换城市，发现本地人常去的小众宝藏。
        </p>
      </div>
    </header>

    <main class="lb-main">
      <div class="lb-intro">
        <div v-for="item in introItems" :key="item.icon" class="lb-intro-item">
          <span class="lb-intro-icon">{{ item.icon }}</span>
          <strong>{{ item.title }}</strong>
          <span>{{ item.desc }}</span>
        </div>
      </div>

      <div class="lb-panel-wrap">
        <LeaderboardPanel :limit="30" />
      </div>
    </main>
  </div>
</template>

<script setup>
import LeaderboardPanel from '../components/LeaderboardPanel.vue'

const introItems = [
  { icon: '🏠', title: '本地人常去', desc: '高评分 + 高真实点评数，经得起反复验证' },
  { icon: '💎', title: '小众宝藏', desc: '评价不多但口碑极好，避开人潮的选择' },
  { icon: '✅', title: '真实点评认证', desc: '收藏与到访行为达标，点评来源可信' }
]
</script>

<style scoped>
.leaderboard-page { min-height: 100vh; background: var(--c-bg, #faf7f2); }
.lb-hero {
  background: linear-gradient(135deg, #2f3b33 0%, #4a5a48 100%);
  color: #fff; padding: 64px 24px 72px;
}
.lb-hero-inner { max-width: 1200px; margin: 0 auto; }
.lb-eyebrow { font-size: 12px; letter-spacing: 3px; opacity: .75; }
.lb-title {
  font-family: var(--font-display, serif); font-size: 42px; font-weight: 700;
  margin: 12px 0 14px; letter-spacing: 2px;
}
.lb-subtitle { margin: 0; font-size: 15px; line-height: 1.8; opacity: .85; max-width: 620px; }
.lb-main { max-width: 1200px; margin: -36px auto 0; padding: 0 24px 60px; }
.lb-intro {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 24px;
}
.lb-intro-item {
  background: #fff; border-radius: 16px; padding: 18px 20px;
  box-shadow: 0 8px 30px rgba(0,0,0,.05); display: flex; flex-direction: column; gap: 6px;
}
.lb-intro-icon { font-size: 22px; }
.lb-intro-item strong { font-size: 15px; color: var(--c-text, #2d2a26); }
.lb-intro-item span:last-child { font-size: 13px; color: var(--c-text2, #777); line-height: 1.6; }
.lb-panel-wrap {
  background: #fff; border-radius: 20px; padding: 28px;
  box-shadow: 0 10px 40px rgba(0,0,0,.06);
}
@media (max-width: 768px) {
  .lb-hero { padding: 40px 16px 60px; }
  .lb-title { font-size: 32px; }
  .lb-main { padding: 0 12px 40px; }
  .lb-intro { grid-template-columns: 1fr; }
  .lb-panel-wrap { padding: 16px; }
}
</style>
