<template>
  <div class="center">
    <div class="card pad box">
      <h1>404</h1>
      <p class="muted">这本书，或者这个页面，似乎不在书架上。</p>
      <div class="flex">
        <el-button type="primary" @click="router.push('/')">回到首页</el-button>
        <el-button @click="router.push('/books')">去书库看看</el-button>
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
}

.box {
  text-align: center;
  max-width: 440px;
}

.box h1 {
  font-size: 56px;
  color: var(--primary);
  margin-bottom: 8px;
}

.box .flex {
  justify-content: center;
  margin-top: 16px;
}
</style>