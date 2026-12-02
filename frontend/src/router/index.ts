import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      { path: 'books', name: 'books', component: () => import('@/views/Books.vue'), meta: { title: '书库' } },
      {
        path: 'books/:id',
        name: 'book-detail',
        component: () => import('@/views/BookDetail.vue'),
        meta: { title: '书籍详情' }
      },
      {
        path: 'booklists',
        name: 'booklists',
        component: () => import('@/views/BookLists.vue'),
        meta: { title: '书单广场' }
      },
      {
        path: 'booklists/:id',
        name: 'booklist-detail',
        component: () => import('@/views/BookListDetail.vue'),
        meta: { title: '书单详情' }
      },
      { path: 'forum', name: 'forum', component: () => import('@/views/Forum.vue'), meta: { title: '论坛' } },
      {
        path: 'posts/:id',
        name: 'post-detail',
        component: () => import('@/views/PostDetail.vue'),
        meta: { title: '帖子详情' }
      },
      {
        path: 'marks',
        name: 'marks',
        component: () => import('@/views/Marks.vue'),
        meta: { title: '我的标记', requiresAuth: true }
      },
      {
        path: 'recommend',
        name: 'recommend',
        component: () => import('@/views/Recommend.vue'),
        meta: { title: '推荐书籍', requiresAuth: true }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      },
      {
        path: 'users/:id',
        name: 'user-profile',
        component: () => import('@/views/UserProfile.vue'),
        meta: { title: '书友主页' }
      },
      {
        path: 'feed',
        name: 'feed',
        component: () => import('@/views/Feed.vue'),
        meta: { title: '关注动态', requiresAuth: true }
      },
      {
        path: 'messages',
        name: 'messages',
        component: () => import('@/views/Messages.vue'),
        meta: { title: '消息中心', requiresAuth: true }
      }
    ]
  },
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, admin: true },
    redirect: '/admin/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '数据概览', requiresAuth: true, admin: true }
      },
      {
        path: 'books',
        name: 'admin-books',
        component: () => import('@/views/admin/AdminBooks.vue'),
        meta: { title: '书籍与分类', requiresAuth: true, admin: true }
      },
      {
        path: 'recommends',
        name: 'admin-recommends',
        component: () => import('@/views/admin/AdminRecommends.vue'),
        meta: { title: '书籍推荐审核', requiresAuth: true, admin: true }
      },
      {
        path: 'reports',
        name: 'admin-reports',
        component: () => import('@/views/admin/AdminReports.vue'),
        meta: { title: '举报处理', requiresAuth: true, admin: true }
      },
      {
        path: 'users',
        name: 'admin-users',
        component: () => import('@/views/admin/AdminUsers.vue'),
        meta: { title: '用户管理', requiresAuth: true, admin: true }
      },
      {
        path: 'content',
        name: 'admin-content',
        component: () => import('@/views/admin/AdminContent.vue'),
        meta: { title: '内容治理', requiresAuth: true, admin: true }
      },
      {
        path: 'settings',
        name: 'admin-settings',
        component: () => import('@/views/admin/AdminSettings.vue'),
        meta: { title: '板块与公告', requiresAuth: true, admin: true }
      },
      {
        path: 'logs',
        name: 'admin-logs',
        component: () => import('@/views/admin/AdminLogs.vue'),
        meta: { title: '操作日志', requiresAuth: true, admin: true }
      }
    ]
  },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/views/Forbidden.vue'),
    meta: { title: '无权限' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) {
      return { el: to.hash, behavior: 'smooth', top: 84 }
    }
    return { top: 0 }
  }
})

router.beforeEach(async (to) => {
  const store = useUserStore()
  document.title = to.meta.title ? `${to.meta.title} · 书语` : '书语 · 小说分享交流平台'

  if (store.token && !store.userInfo) {
    try {
      await store.fetchMe()
    } catch {
      store.clear()
    }
  }
  if (to.meta.requiresAuth && !store.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && !store.isAdmin) {
    return { path: '/403' }
  }
  if ((to.name === 'login' || to.name === 'register') && store.isLogin) {
    return { path: '/' }
  }
  return true
})

export default router
