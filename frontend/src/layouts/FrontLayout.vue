<template>
  <div class="front-shell">
    <header class="site-header">
      <div class="page header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">
            <span class="brand-char">书</span>
            <span class="brand-seal" aria-hidden="true"></span>
          </span>
          <span class="brand-text">
            <strong>书语</strong>
            <em>BOOKTALK · LITERARY SALON</em>
          </span>
        </router-link>

        <nav class="nav" aria-label="主导航">
          <router-link
            v-for="item in navs"
            :key="item.to"
            :to="item.to"
            :class="{ active: isNavActive(item) }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="header-actions">
          <el-input
            v-model="keyword"
            class="search"
            placeholder="搜书名 / 作者…"
            size="small"
            clearable
            @keyup.enter="search"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>

          <template v-if="store.isLogin">
            <el-button
              class="quick-rec"
              size="small"
              round
              plain
              @click="router.push('/recommend')"
            >
              <el-icon><EditPen /></el-icon>
              <span>荐书</span>
            </el-button>

            <el-badge
              :value="store.unreadTotal"
              :hidden="store.unreadTotal <= 0"
              :max="99"
              class="msg-badge"
            >
              <el-button
                circle
                size="small"
                class="msg-btn"
                title="消息中心"
                @click="router.push('/messages')"
              >
                <el-icon><Bell /></el-icon>
              </el-button>
            </el-badge>

            <el-dropdown trigger="click">
              <span class="user-chip">
                <el-avatar :size="28" :src="store.userInfo?.avatar || undefined" class="user-avatar">
                  {{ firstChar(store.displayName) }}
                </el-avatar>
                <span class="user-name">{{ store.displayName }}</span>
                <span v-if="store.isAdmin" class="admin-dot" title="管理员"></span>
                <el-icon class="caret"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/profile')">
                    <el-icon><User /></el-icon>
                    <span>个人中心</span>
                  </el-dropdown-item>
                  <el-dropdown-item @click="router.push('/feed')">
                    <el-icon><Compass /></el-icon>
                    <span>关注动态</span>
                  </el-dropdown-item>
                  <el-dropdown-item @click="router.push('/messages')">
                    <el-icon><Bell /></el-icon>
                    <span>消息中心{{ store.unreadTotal > 0 ? `（${store.unreadTotal}）` : '' }}</span>
                  </el-dropdown-item>
                  <el-dropdown-item @click="router.push('/marks')">
                    <el-icon><CollectionTag /></el-icon>
                    <span>我的标记</span>
                  </el-dropdown-item>
                  <el-dropdown-item @click="router.push('/recommend')">
                    <el-icon><Promotion /></el-icon>
                    <span>推荐书籍</span>
                  </el-dropdown-item>
                  <el-dropdown-item v-if="store.isAdmin" divided @click="router.push('/admin')">
                    <el-icon><Setting /></el-icon>
                    <span>管理后台</span>
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">
                    <el-icon><SwitchButton /></el-icon>
                    <span>退出登录</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" round @click="router.push('/register')">加入书语</el-button>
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
      <div class="page footer-grid">
        <div class="footer-brand">
          <div class="flex">
            <span class="brand-mark sm">
              <span class="brand-char">书</span>
            </span>
            <div>
              <strong class="footer-title">书语 · BOOKTALK</strong>
              <p class="muted tiny footer-tagline">只聊书，不收录正文 · 现代文学分享社区</p>
            </div>
          </div>
        </div>

        <div class="footer-links">
          <router-link to="/books">书库目录</router-link>
          <router-link to="/booklists">书单广场</router-link>
          <router-link to="/forum">书友论坛</router-link>
          <router-link to="/recommend">推荐一本书</router-link>
        </div>

        <div class="footer-note muted tiny">
          平台仅收录书籍元数据与合法外链，用于书友评分、书评交流与主题书单整理。
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { firstChar } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const keyword = ref('')

const navs = computed(() => {
  const base = [
    { to: '/', label: '首页', match: ['/'] },
    { to: '/books', label: '书库', match: ['/books'] },
    { to: '/booklists', label: '书单广场', match: ['/booklists'] },
    { to: '/forum', label: '论坛', match: ['/forum', '/posts'] }
  ]
  if (store.isLogin) {
    base.push({ to: '/feed', label: '动态', match: ['/feed'] })
  }
  return base
})

function isNavActive(item: { to: string; match: string[] }) {
  if (item.to === '/') return route.path === '/'
  return item.match.some((prefix) => route.path === prefix || route.path.startsWith(`${prefix}/`))
}

function search() {
  router.push({ path: '/books', query: keyword.value ? { keyword: keyword.value } : {} })
}

async function handleLogout() {
  await store.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

onMounted(() => {
  if (store.isLogin) {
    store.fetchUnread()
  }
})

watch(
  () => [store.isLogin, route.fullPath],
  () => {
    if (store.isLogin) {
      store.fetchUnread()
    }
  }
)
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
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  background: rgba(246, 242, 234, 0.86);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  background: linear-gradient(145deg, #2b6b5c, #184339);
  color: #f8f3e7;
  display: grid;
  place-items: center;
  position: relative;
  box-shadow: 0 4px 12px rgba(24, 67, 57, 0.22);
  border: 1px solid rgba(216, 182, 121, 0.35);
}

.brand-mark.sm {
  width: 34px;
  height: 34px;
  border-radius: 9px;
}

.brand-char {
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  line-height: 1;
}

.brand-mark.sm .brand-char {
  font-size: 17px;
}

.brand-seal {
  position: absolute;
  top: 5px;
  right: 5px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--seal);
  box-shadow: 0 0 0 1px rgba(248, 243, 231, 0.45);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-family: var(--font-serif);
  font-size: 18px;
  letter-spacing: 0.14em;
  color: var(--ink);
}

.brand-text em {
  font-style: normal;
  font-size: 9.5px;
  color: var(--muted);
  letter-spacing: 0.12em;
  margin-top: 2px;
}

.nav {
  display: flex;
  gap: 4px;
  flex: 1;
}

.nav a {
  padding: 7px 15px;
  border-radius: 999px;
  font-size: 14px;
  color: var(--ink-soft);
  font-weight: 500;
  transition: all 0.18s ease;
  position: relative;
}

.nav a:hover {
  background: rgba(36, 92, 79, 0.08);
  color: var(--primary-deep);
}

.nav a.active {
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
  width: 204px;
}

.search :deep(.el-input__wrapper) {
  border-radius: 999px;
  background: rgba(255, 253, 249, 0.85);
}

.msg-badge {
  display: inline-flex;
  align-items: center;
}

.msg-btn {
  border-color: var(--line);
  background: var(--card);
  color: var(--ink-soft);
}

.msg-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 7px;
  cursor: pointer;
  padding: 3px 10px 3px 3px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: var(--card);
  box-shadow: var(--shadow-xs);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.user-chip:hover {
  border-color: var(--primary);
  box-shadow: var(--shadow-sm);
}

.user-avatar {
  background: var(--primary);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.user-name {
  font-size: 13px;
  font-weight: 500;
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent);
}

.caret {
  font-size: 11px;
  color: var(--muted);
}

.site-main {
  flex: 1;
  padding: 30px 0 64px;
}

.site-footer {
  border-top: 1px solid var(--line);
  background: linear-gradient(180deg, var(--paper-soft), var(--paper-deep));
  padding: 28px 0;
}

.footer-grid {
  display: grid;
  grid-template-columns: 1.2fr auto 1.2fr;
  align-items: center;
  gap: 20px;
}

.footer-title {
  font-family: var(--font-serif);
  font-size: 15px;
  letter-spacing: 0.08em;
}

.footer-tagline {
  margin: 2px 0 0;
}

.footer-links {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.footer-links a {
  font-size: 13px;
  color: var(--ink-soft);
  transition: color 0.18s ease;
}

.footer-links a:hover {
  color: var(--primary);
}

.footer-note {
  text-align: right;
  line-height: 1.6;
}

@media (max-width: 960px) {
  .header-inner {
    height: auto;
    padding: 12px 0;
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
    width: 148px;
  }
  .quick-rec,
  .user-name,
  .caret {
    display: none;
  }
  .footer-grid {
    grid-template-columns: 1fr;
    text-align: left;
  }
  .footer-note {
    text-align: left;
  }
}
</style>
