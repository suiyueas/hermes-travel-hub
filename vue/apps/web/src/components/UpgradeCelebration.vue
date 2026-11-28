<template>
  <Teleport to="body">
    <Transition name="celebrate">
      <div v-if="visible" class="celebrate-mask" @click.self="$emit('close')">
        <div class="celebrate-card">
          <div class="confetti">
            <span v-for="i in 14" :key="i" :style="{ '--i': i }" />
          </div>
          <div class="celebrate-icon">{{ level?.icon || '🎉' }}</div>
          <h2>等级提升！</h2>
          <p>恭喜解锁 <strong :style="{ color: level?.color || '#C8553D' }">{{ level?.levelName || '新等级' }}</strong></p>
          <p class="celebrate-sub">新的积分倍率 {{ level?.pointMultiplier || 1 }}x，更多权益等你发现</p>
          <button class="celebrate-btn" @click="$emit('close')">太棒了</button>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
defineProps({
  visible: { type: Boolean, default: false },
  level: { type: Object, default: null }
})
defineEmits(['close'])
</script>

<style scoped>
.celebrate-mask { position: fixed; inset: 0; z-index: 3000; display: flex; align-items: center; justify-content: center; background: rgba(26,22,20,.55); backdrop-filter: blur(4px); }
.celebrate-card { position: relative; width: min(380px, 88vw); padding: 36px 28px 30px; text-align: center; border-radius: 24px; background: #fff; box-shadow: 0 24px 70px rgba(0,0,0,.25); overflow: hidden; }
.celebrate-icon { position: relative; z-index: 1; font-size: 64px; line-height: 1; animation: pop .6s cubic-bezier(.2,1.4,.4,1) both; }
.celebrate-card h2 { position: relative; z-index: 1; margin: 16px 0 6px; font-size: 26px; color: #1A1614; }
.celebrate-card p { position: relative; z-index: 1; margin: 4px 0; font-size: 15px; color: #5A5550; }
.celebrate-sub { font-size: 13px !important; color: #9A9590 !important; }
.celebrate-btn { position: relative; z-index: 1; margin-top: 22px; padding: 10px 36px; border: none; border-radius: 100px; background: #C8553D; color: #fff; font-size: 14px; cursor: pointer; }
.celebrate-btn:hover { background: #B54832; }
.confetti { position: absolute; inset: 0; pointer-events: none; }
.confetti span { position: absolute; top: -20px; left: calc(var(--i) * 7% - 3%); width: 8px; height: 14px; border-radius: 2px; background: hsl(calc(var(--i) * 47), 70%, 60%); animation: fall calc(1.6s + var(--i) * .08s) linear infinite; animation-delay: calc(var(--i) * -.18s); }
@keyframes pop { from { transform: scale(.3); opacity: 0; } to { transform: scale(1); opacity: 1; } }
@keyframes fall { to { transform: translateY(420px) rotate(540deg); opacity: 0; } }
.celebrate-enter-active, .celebrate-leave-active { transition: opacity .25s; }
.celebrate-enter-from, .celebrate-leave-to { opacity: 0; }
</style>
