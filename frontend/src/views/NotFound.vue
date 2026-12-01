<template>
  <div class="center">
    <div class="card pad box">
      <svg class="illus" viewBox="0 0 120 90" aria-hidden="true">
        <rect x="20" y="18" width="36" height="54" rx="4" fill="#e6f0ec" stroke="#245c4f" stroke-width="1.8" />
        <rect x="64" y="18" width="36" height="54" rx="4" fill="#faf7f1" stroke="#b8833e" stroke-width="1.8" stroke-dasharray="4 3" />
        <line x1="28" y1="32" x2="48" y2="32" stroke="#245c4f" stroke-width="1.8" stroke-linecap="round" />
        <line x1="28" y1="42" x2="44" y2="42" stroke="#245c4f" stroke-width="1.8" stroke-linecap="round" />
      </svg>
      <span class="kicker">PAGE NOT FOUND</span>
      <h1>404</h1>
      <p class="muted">这本书，或者这个页面，似乎暂时不在书架上。</p>
      <div class="flex">
        <el-button type="primary" round @click="router.push('/')">回到首页</el-button>
        <el-button round @click="router.push('/books')">去书库看看</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<style scoped>
.center {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 20px;
  background:
    radial-gradient(circle at 20% 20%, rgba(36, 92, 79, 0.08), transparent 45%),
    var(--paper);
}

.box {
  text-align: center;
  max-width: 440px;
  padding: 36px 32px;
}

.illus {
  width: 110px;
  height: 82px;
  margin-bottom: 6px;
}

.kicker {
  display: block;
  font-size: 11px;
  letter-spacing: 0.22em;
  color: var(--accent);
  font-weight: 600;
}

.box h1 {
  font-size: 56px;
  color: var(--primary);
  margin: 4px 0 8px;
  line-height: 1.1;
}

.box .flex {
  justify-content: center;
  margin-top: 20px;
}
</style>
