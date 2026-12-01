<template>
  <div class="center">
    <div class="card pad box">
      <svg class="illus" viewBox="0 0 120 90" aria-hidden="true">
        <rect x="34" y="38" width="52" height="38" rx="7" fill="#faeae7" stroke="#b6493b" stroke-width="1.8" />
        <path d="M46 38 V28 A14 14 0 0 1 74 28 V38" fill="none" stroke="#b6493b" stroke-width="2" />
        <circle cx="60" cy="56" r="4" fill="#b6493b" />
      </svg>
      <span class="kicker">ACCESS DENIED</span>
      <h1>403</h1>
      <p class="muted">这个区域需要管理员权限才能访问。</p>
      <div class="flex">
        <el-button type="primary" round @click="router.push('/')">返回首页</el-button>
        <el-button round @click="router.back()">返回上一页</el-button>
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
    radial-gradient(circle at 80% 20%, rgba(182, 73, 59, 0.08), transparent 45%),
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
  color: var(--seal);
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
