<template>
  <div v-if="user" class="page">
    <section class="card profile-card">
      <div class="profile-banner"></div>
      <div class="profile-body">
        <div class="profile-main">
          <el-avatar :size="84" :src="user.avatar || undefined" class="avatar">
            {{ firstChar(user.nickname) }}
          </el-avatar>
          <div class="grow">
            <div class="flex wrap">
              <h1 class="name">{{ user.nickname }}</h1>
              <el-tag v-if="user.superAdmin" size="small" type="warning" effect="dark">超级管理员</el-tag>
              <el-tag v-else-if="user.admin" size="small" type="success" effect="plain">管理员</el-tag>
              <el-tag v-else size="small" effect="plain">书友</el-tag>
              <span class="level-pill">Lv.{{ user.level }} {{ user.levelName }}</span>
              <span class="points-pill">积分 {{ user.points }}</span>
            </div>
            <p class="muted small bio">{{ user.bio || '这位书友很安静，还没有写个人简介。' }}</p>
            <div class="muted tiny">
              @{{ user.username }} · 加入于 {{ formatDate(user.createTime) }}
            </div>
          </div>
          <div v-if="!isSelf" class="actions">
            <el-button
              :type="user.followed ? 'default' : 'primary'"
              round
              :loading="followLoading"
              @click="handleFollow"
            >
              {{ user.followed ? '已关注' : '+ 关注' }}
            </el-button>
            <el-button round plain @click="goMessage">
              <el-icon><ChatLineRound /></el-icon>
              <span>发私信</span>
            </el-button>
          </div>
          <div v-else class="actions">
            <el-button round plain @click="router.push('/profile')">编辑我的资料</el-button>
          </div>
        </div>

        <div class="profile-stats">
          <button type="button" class="p-stat" :class="{ active: tab === 'reviews' }" @click="tab = 'reviews'">
            <strong>{{ user.reviewCount }}</strong>
            <span>篇书评</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'booklists' }" @click="tab = 'booklists'">
            <strong>{{ user.bookListCount }}</strong>
            <span>个公开书单</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'posts' }" @click="tab = 'posts'">
            <strong>{{ user.postCount }}</strong>
            <span>篇帖子</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'following' }" @click="tab = 'following'">
            <strong>{{ user.followingCount }}</strong>
            <span>关注</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'followers' }" @click="tab = 'followers'">
            <strong>{{ user.followerCount }}</strong>
            <span>粉丝</span>
          </button>
        </div>
      </div>
    </section>

    <el-tabs v-model="tab" class="tabs" @tab-change="onTabChange">
      <el-tab-pane label="TA 的书评" name="reviews">
        <div v-loading="reviewLoading" class="card pad">
          <ReviewItem
            v-for="review in reviews"
            :key="review.id"
            :review="review"
            show-book
            :disable-reply="!isSelf"
          />
          <el-empty v-if="!reviews.length && !reviewLoading" description="暂无公开书评" />
          <div v-if="reviewTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="reviewTotal"
              :page-size="pageSize"
              :current-page="reviewPage"
              @current-change="(p: number) => { reviewPage = p; loadReviews() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="公开书单" name="booklists">
        <div v-loading="listLoading" class="card pad">
          <div v-for="list in bookLists" :key="list.id" class="row">
            <div class="grow">
              <router-link :to="`/booklists/${list.id}`" class="row-title">{{ list.title }}</router-link>
              <div class="muted tiny">{{ list.itemCount }} 本 · {{ list.subscribeCount }} 人订阅</div>
            </div>
            <el-button size="small" round plain @click="router.push(`/booklists/${list.id}`)">查看</el-button>
          </div>
          <el-empty v-if="!bookLists.length && !listLoading" description="暂无公开书单" />
          <div v-if="listTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="listTotal"
              :page-size="pageSize"
              :current-page="listPage"
              @current-change="(p: number) => { listPage = p; loadLists() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="发布的帖子" name="posts">
        <div v-loading="postLoading" class="card pad">
          <div v-for="post in posts" :key="post.id" class="row">
            <div class="grow">
              <router-link :to="`/posts/${post.id}`" class="row-title">{{ post.title }}</router-link>
              <div class="muted tiny">
                {{ post.boardName }} · {{ post.replyCount }} 回复 · {{ post.viewCount }} 浏览 ·
                {{ formatDate(post.createTime) }}
              </div>
            </div>
          </div>
          <el-empty v-if="!posts.length && !postLoading" description="暂无帖子" />
          <div v-if="postTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="postTotal"
              :page-size="pageSize"
              :current-page="postPage"
              @current-change="(p: number) => { postPage = p; loadPosts() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="关注" name="following">
        <div v-loading="followListLoading" class="card pad">
          <div v-for="item in followingList" :key="item.id" class="user-row">
            <router-link :to="`/users/${item.id}`" class="flex grow">
              <el-avatar :size="40" :src="item.avatar || undefined" class="u-avatar">
                {{ firstChar(item.nickname) }}
              </el-avatar>
              <div class="grow">
                <div class="flex wrap">
                  <strong class="user-link">{{ item.nickname }}</strong>
                  <span class="level-pill">Lv.{{ item.level }} {{ item.levelName }}</span>
                </div>
                <div class="muted tiny line-clamp-1">{{ item.bio || '暂无简介' }}</div>
              </div>
            </router-link>
            <el-button
              v-if="item.id !== store.userInfo?.id"
              size="small"
              round
              :type="item.followed ? 'default' : 'primary'"
              plain
              @click="toggleListFollow(item)"
            >
              {{ item.followed ? '已关注' : '关注' }}
            </el-button>
          </div>
          <el-empty v-if="!followingList.length && !followListLoading" description="还没有关注任何书友" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="粉丝" name="followers">
        <div v-loading="followerListLoading" class="card pad">
          <div v-for="item in followerList" :key="item.id" class="user-row">
            <router-link :to="`/users/${item.id}`" class="flex grow">
              <el-avatar :size="40" :src="item.avatar || undefined" class="u-avatar">
                {{ firstChar(item.nickname) }}
              </el-avatar>
              <div class="grow">
                <div class="flex wrap">
                  <strong class="user-link">{{ item.nickname }}</strong>
                  <span class="level-pill">Lv.{{ item.level }} {{ item.levelName }}</span>
                </div>
                <div class="muted tiny line-clamp-1">{{ item.bio || '暂无简介' }}</div>
              </div>
            </router-link>
            <el-button
              v-if="item.id !== store.userInfo?.id"
              size="small"
              round
              :type="item.followed ? 'default' : 'primary'"
              plain
              @click="toggleListFollow(item)"
            >
              {{ item.followed ? '已关注' : '关注' }}
            </el-button>
          </div>
          <el-empty v-if="!followerList.length && !followerListLoading" description="暂无粉丝" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>

  <div v-else-if="loading" class="page loading">
    <el-skeleton :rows="6" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ReviewItem from '@/components/ReviewItem.vue'
import { getBookLists } from '@/api/booklist'
import {
  getFollowers,
  getFollowing,
  getPublicUser,
  getUserPosts,
  getUserReviews,
  toggleFollow
} from '@/api/social'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate } from '@/utils/format'
import type { BookList, FollowUser, Post, PublicUser, Review } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const userId = computed(() => Number(route.params.id))
const isSelf = computed(() => store.isLogin && store.userInfo?.id === userId.value)

const user = ref<PublicUser | null>(null)
const loading = ref(true)
const followLoading = ref(false)
const tab = ref('reviews')
const pageSize = 8

const reviews = ref<Review[]>([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewLoading = ref(false)

const bookLists = ref<BookList[]>([])
const listTotal = ref(0)
const listPage = ref(1)
const listLoading = ref(false)

const posts = ref<Post[]>([])
const postTotal = ref(0)
const postPage = ref(1)
const postLoading = ref(false)

const followingList = ref<FollowUser[]>([])
const followListLoading = ref(false)
const followerList = ref<FollowUser[]>([])
const followerListLoading = ref(false)

async function loadProfile() {
  loading.value = true
  try {
    user.value = await getPublicUser(userId.value)
  } finally {
    loading.value = false
  }
}

async function loadReviews() {
  reviewLoading.value = true
  try {
    const data = await getUserReviews(userId.value, { current: reviewPage.value, size: pageSize })
    reviews.value = data.records
    reviewTotal.value = data.total
  } finally {
    reviewLoading.value = false
  }
}

async function loadLists() {
  listLoading.value = true
  try {
    const data = await getBookLists({ userId: userId.value, current: listPage.value, size: pageSize })
    bookLists.value = data.records
    listTotal.value = data.total
  } finally {
    listLoading.value = false
  }
}

async function loadPosts() {
  postLoading.value = true
  try {
    const data = await getUserPosts(userId.value, { current: postPage.value, size: pageSize })
    posts.value = data.records
    postTotal.value = data.total
  } finally {
    postLoading.value = false
  }
}

async function loadFollowing() {
  followListLoading.value = true
  try {
    const data = await getFollowing(userId.value, { current: 1, size: 50 })
    followingList.value = data.records
  } finally {
    followListLoading.value = false
  }
}

async function loadFollowers() {
  followerListLoading.value = true
  try {
    const data = await getFollowers(userId.value, { current: 1, size: 50 })
    followerList.value = data.records
  } finally {
    followerListLoading.value = false
  }
}

function onTabChange(name: string | number) {
  if (name === 'booklists' && !bookLists.value.length) loadLists()
  if (name === 'posts' && !posts.value.length) loadPosts()
  if (name === 'following' && !followingList.value.length) loadFollowing()
  if (name === 'followers' && !followerList.value.length) loadFollowers()
}

async function handleFollow() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!user.value) return
  followLoading.value = true
  try {
    const data = await toggleFollow(user.value.id)
    user.value.followed = data.followed
    user.value.followerCount = data.followerCount
    ElMessage.success(data.followed ? '已关注' : '已取消关注')
  } finally {
    followLoading.value = false
  }
}

async function toggleListFollow(item: FollowUser) {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const data = await toggleFollow(item.id)
  item.followed = data.followed
  ElMessage.success(data.followed ? '已关注' : '已取消关注')
}

function goMessage() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  router.push({ path: '/messages', query: { tab: 'dm', userId: String(userId.value) } })
}

async function initAll() {
  tab.value = 'reviews'
  reviewPage.value = 1
  listPage.value = 1
  postPage.value = 1
  bookLists.value = []
  posts.value = []
  followingList.value = []
  followerList.value = []
  await loadProfile()
  await loadReviews()
}

watch(
  () => route.params.id,
  (val) => {
    if (route.name === 'user-profile' && val) {
      initAll()
    }
  }
)

onMounted(initAll)
</script>

<style scoped>
.profile-card {
  overflow: hidden;
  margin-bottom: 24px;
}

.profile-banner {
  height: 76px;
  background: linear-gradient(125deg, #215447 0%, #387565 55%, #b8833e33 100%);
}

.profile-body {
  padding: 0 28px 22px;
}

.profile-main {
  display: flex;
  align-items: flex-end;
  gap: 20px;
  margin-top: -36px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.avatar {
  background: var(--primary);
  color: #fff;
  font-size: 28px;
  border: 4px solid var(--card);
  box-shadow: var(--shadow-sm);
  flex-shrink: 0;
}

.name {
  font-size: 26px;
  margin-right: 4px;
}

.points-pill {
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  color: var(--ink-soft);
  font-weight: 500;
}

.bio {
  margin: 6px 0 4px;
  max-width: 560px;
}

.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.profile-stats {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
}

.p-stat {
  border: 1px solid var(--line);
  background: var(--paper-soft);
  border-radius: 10px;
  padding: 10px 14px;
  display: flex;
  align-items: baseline;
  gap: 6px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.p-stat strong {
  font-family: var(--font-serif);
  font-size: 20px;
  color: var(--primary-deep);
}

.p-stat span {
  font-size: 12.5px;
  color: var(--muted);
}

.p-stat:hover,
.p-stat.active {
  background: var(--primary-soft);
  border-color: rgba(36, 92, 79, 0.35);
}

.tabs {
  margin-bottom: 8px;
}

.row,
.user-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 8px;
  margin: 0 -8px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
}

.row:last-child,
.user-row:last-child {
  border-bottom: none;
}

.row:hover,
.user-row:hover {
  background: var(--paper-soft);
}

.row-title {
  font-family: var(--font-serif);
  font-size: 15.5px;
  font-weight: 600;
  color: var(--ink);
}

.row-title:hover {
  color: var(--primary);
}

.u-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
  flex-shrink: 0;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 760px) {
  .profile-stats {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
