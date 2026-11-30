<template>
  <el-container class="admin-shell">
    <el-aside width="216px" class="admin-aside">
      <div class="admin-brand">
        <span class="brand-mark">书</span>
        <div>
          <strong>书语</strong>
          <small>管理后台</small>
        </div>
      </div>

      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/admin/books">
          <el-icon><Reading /></el-icon>
          <span>书籍与分类</span>
        </el-menu-item>
        <el-menu-item index="/admin/recommends">
          <el-icon><Stamp /></el-icon>
          <span>推荐审核</span>
        </el-menu-item>
        <el-menu-item index="/admin/reports">
          <el-icon><Warning /></el-icon>
          <span>举报处理</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/content">
          <el-icon><Document /></el-icon>
          <span>内容治理</span>
        </el-menu-item>
        <el-menu-item index="/admin/settings">
          <el-icon><Setting /></el-icon>
          <span>板块与公告</span>
        </el-menu-item>
      </el-menu>

      <div class="admin-aside-foot">
        <el-button text @click="router.push('/')">
          <el-icon><Back /></el-icon>
          <span>返回前台</span>
        </el-button>
      </div>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="flex">
          <h2 class="admin-title">{{ route.meta.title || '管理后台' }}</h2>
          <el-tag size="small" type="success" effect="plain">管理员</el-tag>
        </div>
        <div class="flex">
          <span class="muted small">{{ store.displayName }}</span>
          <el-button text @click="handleLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

async function handleLogout() {
  await store.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  background: #f4f1ea;
}

.admin-aside {
  background: #22362f;
  color: #d7e0db;
  display: flex;
  flex-direction: column;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.12);
  display: grid;
  place-items: center;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 18px;
}

.admin-brand strong {
  display: block;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  letter-spacing: 0.12em;
  font-size: 16px;
  color: #fff;
}

.admin-brand small {
  font-size: 11px;
  color: #a9bbb3;
  letter-spacing: 0.1em;
}

.admin-menu {
  border-right: none;
  background: transparent;
  flex: 1;
  padding: 10px 8px;
}

.admin-menu :deep(.el-menu-item) {
  color: #c2d1ca;
  border-radius: 8px;
  margin-bottom: 4px;
}

.admin-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: #2f6f5f;
  color: #fff;
}

.admin-aside-foot {
  padding: 12px 16px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-aside-foot .el-button {
  color: #c2d1ca;
}

.admin-header {
  height: 64px;
  background: #fffdf9;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.admin-title {
  font-size: 18px;
}

.admin-main {
  padding: 22px;
}
</style>
