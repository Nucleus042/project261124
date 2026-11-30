<template>
  <div class="front-shell">
    <header class="site-header">
      <div class="page header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">书</span>
          <span class="brand-text">
            <strong>书语</strong>
            <em>小说分享交流平台</em>
          </span>
        </router-link>

        <nav class="nav">
          <router-link v-for="item in navs" :key="item.to" :to="item.to">{{ item.label }}</router-link>
        </nav>

        <div class="header-actions">
          <el-input
            v-model="keyword"
            class="search"
            placeholder="搜书名 / 作者"
            size="small"
            clearable
            @keyup.enter="search"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>

          <template v-if="store.isLogin">
            <el-dropdown trigger="click">
              <span class="user-chip">
                <el-avatar :size="28" :src="store.userInfo?.avatar || undefined">
                  {{ firstChar(store.displayName) }}
                </el-avatar>
                <span class="user-name">{{ store.displayName }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/profile')">个人中心</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/marks')">我的标记</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/recommend')">推荐书籍</el-dropdown-item>
                  <el-dropdown-item v-if="store.isAdmin" divided @click="router.push('/admin')">
                    管理后台
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" round @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="site-main">
      <router-view v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="site-footer">
      <div class="page footer-inner">
        <div>
          <strong>书语</strong>
          <span class="muted small"> · 只聊书，不收录正文</span>
        </div>
        <div class="muted tiny">书籍元数据与外链仅用于分享交流 · 网络应用程序开发课程设计</div>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { firstChar } from '@/utils/format'

const router = useRouter()
const store = useUserStore()
const keyword = ref('')

const navs = [
  { to: '/', label: '首页' },
  { to: '/books', label: '书库' },
  { to: '/booklists', label: '书单广场' },
  { to: '/forum', label: '论坛' }
]

function search() {
  router.push({ path: '/books', query: keyword.value ? { keyword: keyword.value } : {} })
}

async function handleLogout() {
  await store.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}
</script>

<style scoped>
.front-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.site-header {
  position: sticky;
  top: 0;
  z-index: 30;
  backdrop-filter: blur(14px);
  background: rgba(245, 241, 232, 0.88);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  height: 66px;
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(150deg, #2f6f5f, #1f4a40);
  color: #f8f3e7;
  display: grid;
  place-items: center;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 20px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 18px;
  letter-spacing: 0.12em;
}

.brand-text em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0.08em;
}

.nav {
  display: flex;
  gap: 6px;
  flex: 1;
}

.nav a {
  padding: 7px 14px;
  border-radius: 999px;
  font-size: 14px;
  color: #57503f;
  transition: all 0.18s ease;
}

.nav a:hover {
  background: rgba(47, 111, 95, 0.08);
  color: var(--primary-deep);
}

.nav a.router-link-exact-active {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search {
  width: 190px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 10px 4px 4px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: var(--card);
}

.user-name {
  font-size: 13px;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.site-main {
  flex: 1;
  padding: 28px 0 56px;
}

.site-footer {
  border-top: 1px solid var(--line);
  background: var(--paper-deep);
  padding: 22px 0;
}

.footer-inner {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 13px;
}

@media (max-width: 900px) {
  .header-inner {
    height: auto;
    padding: 10px 0;
    flex-wrap: wrap;
    gap: 10px;
  }
  .nav {
    order: 3;
    flex: 0 0 100%;
    width: 100%;
    overflow-x: auto;
    padding-bottom: 2px;
  }
  .nav a {
    white-space: nowrap;
  }
  .header-actions {
    margin-left: auto;
  }
  .search {
    width: 140px;
  }
  .user-name {
    display: none;
  }
}
</style>
