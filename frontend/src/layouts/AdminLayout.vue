<template>
  <el-container class="admin-shell">
    <el-aside width="232px" class="admin-aside">
      <div class="admin-brand">
        <span class="brand-mark">
          <span>书</span>
          <span class="brand-seal" aria-hidden="true"></span>
        </span>
        <div>
          <strong>书语</strong>
          <small>ADMIN CONSOLE</small>
        </div>
      </div>

      <el-menu :default-active="route.path" router class="admin-menu">
        <div class="menu-group">工作台</div>
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据概览</span>
        </el-menu-item>

        <div class="menu-group">书库与审核</div>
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

        <div class="menu-group">社区与系统</div>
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
        <el-menu-item index="/admin/logs">
          <el-icon><List /></el-icon>
          <span>操作日志</span>
        </el-menu-item>
      </el-menu>

      <div class="admin-aside-foot">
        <button type="button" class="back-front-btn" @click="router.push('/')">
          <el-icon><Back /></el-icon>
          <span>返回前台首页</span>
        </button>
      </div>
    </el-aside>

    <el-container class="admin-body">
      <el-header class="admin-header">
        <div class="flex header-left">
          <h2 class="admin-title">{{ route.meta.title || '管理后台' }}</h2>
          <el-tag size="small" :type="store.isSuperAdmin ? 'warning' : 'success'" effect="plain">
            {{ store.isSuperAdmin ? '超级管理员控制台' : '管理员控制台' }}
          </el-tag>
        </div>
        <div class="flex admin-user-bar">
          <el-button type="primary" size="small" round class="header-home-btn" @click="router.push('/')">
            <el-icon><HomeFilled /></el-icon>
            <span>返回首页</span>
          </el-button>
          <div class="admin-chip">
            <el-avatar :size="26" :src="store.userInfo?.avatar || undefined" class="admin-avatar">
              {{ firstChar(store.displayName) }}
            </el-avatar>
            <span class="small chip-name">{{ store.displayName }}</span>
          </div>
          <el-button size="small" round plain @click="handleLogout">退出登录</el-button>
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
import { firstChar } from '@/utils/format'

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
  background: var(--paper);
}

.admin-aside {
  background: linear-gradient(180deg, #1b312a 0%, #142520 100%);
  color: #d7e0db;
  display: flex;
  flex-direction: column;
  border-right: 1px solid rgba(255, 255, 255, 0.06);
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(216, 182, 121, 0.36);
  display: grid;
  place-items: center;
  font-family: var(--font-serif);
  font-size: 19px;
  color: #f8f2e4;
  position: relative;
}

.brand-seal {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 4.5px;
  height: 4.5px;
  border-radius: 50%;
  background: var(--seal);
}

.admin-brand strong {
  display: block;
  font-family: var(--font-serif);
  letter-spacing: 0.14em;
  font-size: 16px;
  color: #fff;
}

.admin-brand small {
  font-size: 9.5px;
  color: #a9bbb3;
  letter-spacing: 0.14em;
}

.admin-menu {
  border-right: none;
  background: transparent;
  flex: 1;
  padding: 12px 10px;
}

.menu-group {
  font-size: 10.5px;
  letter-spacing: 0.12em;
  color: rgba(215, 224, 219, 0.45);
  padding: 12px 12px 6px;
}

.menu-group:first-child {
  padding-top: 4px;
}

.admin-menu :deep(.el-menu-item) {
  color: #c2d1ca;
  border-radius: 10px;
  height: 42px;
  line-height: 42px;
  margin-bottom: 4px;
  position: relative;
}

.admin-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(47, 111, 95, 0.9), rgba(36, 92, 79, 0.72));
  color: #fff;
  font-weight: 500;
}

.admin-menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 9px;
  bottom: 9px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #e2c895;
}

.admin-aside-foot {
  padding: 14px 14px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.back-front-btn {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid rgba(226, 200, 149, 0.45);
  background: rgba(226, 200, 149, 0.14);
  color: #f6eedc;
  font-family: inherit;
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.18s ease;
}

.back-front-btn:hover {
  background: rgba(226, 200, 149, 0.25);
  border-color: #e2c895;
  color: #fff;
}

.admin-header {
  min-height: 66px;
  height: auto;
  background: rgba(255, 253, 249, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 24px;
  flex-wrap: wrap;
}

.header-left {
  gap: 10px;
  flex-wrap: wrap;
}

.admin-title {
  font-size: 20px;
}

.admin-user-bar {
  gap: 10px;
  flex-wrap: wrap;
  margin-left: auto;
}

.header-home-btn {
  font-weight: 600;
}

.admin-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 3px 12px 3px 4px;
  border-radius: 999px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.admin-avatar {
  background: var(--primary);
  color: #fff;
  font-size: 12px;
}

.admin-body {
  min-width: 0;
}

.admin-main {
  padding: 24px;
  min-width: 0;
}

@media (max-width: 900px) {
  .admin-shell {
    flex-direction: column;
  }
  .admin-aside {
    width: 100% !important;
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  }
  .admin-brand {
    padding: 12px 16px;
  }
  .menu-group {
    display: none;
  }
  .admin-menu {
    display: flex;
    flex-direction: row;
    overflow-x: auto;
    gap: 6px;
    padding: 8px 12px;
  }
  .admin-menu :deep(.el-menu-item) {
    height: 36px;
    line-height: 36px;
    margin-bottom: 0;
    flex-shrink: 0;
  }
  .admin-aside-foot {
    display: none;
  }
  .admin-header {
    padding: 10px 14px;
  }
  .chip-name {
    display: none;
  }
  .admin-main {
    padding: 14px;
  }
}
</style>
