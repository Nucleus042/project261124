<template>
  <div class="page-narrow">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">FOLLOWING FEED</span>
        <h1>关注动态</h1>
        <p class="page-hero-sub">已关注书友的最新书评与主题书单</p>
      </div>
      <el-radio-group v-model="type" size="small" @change="reload">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="review">书评</el-radio-button>
        <el-radio-button value="booklist">书单</el-radio-button>
      </el-radio-group>
    </header>

    <div v-loading="loading" class="feed-list">
      <article v-for="item in items" :key="`${item.type}-${item.id}`" class="card feed-card">
        <div class="feed-head">
          <router-link :to="`/users/${item.userId}`" class="flex">
            <el-avatar :size="38" :src="item.avatar || undefined" class="feed-avatar">
              {{ firstChar(item.nickname) }}
            </el-avatar>
            <div>
              <div class="flex wrap">
                <strong class="user-link">{{ item.nickname }}</strong>
                <span v-if="item.authorLevel" class="level-pill">
                  Lv.{{ item.authorLevel }} {{ item.authorLevelName }}
                </span>
                <span class="muted tiny">
                  {{ item.type === 'review' ? '发表了书评' : '创建了公开书单' }}
                </span>
              </div>
              <div class="muted tiny">{{ timeAgo(item.createTime) }}</div>
            </div>
          </router-link>
        </div>

        <template v-if="item.type === 'review'">
          <div class="review-box">
            <router-link :to="`/books/${item.bookId}`" class="book-thumb">
              <BookCover
                :book="{ title: item.bookTitle || '书籍', author: '', cover: item.bookCover }"
                width="60px"
                radius="6px"
              />
            </router-link>
            <div class="grow">
              <div class="flex wrap">
                <router-link :to="`/books/${item.bookId}`" class="book-link">
                  《{{ item.bookTitle }}》
                </router-link>
                <el-rate :model-value="item.score || 0" disabled size="small" />
                <span v-if="item.featured === 1" class="badge-featured">加精</span>
              </div>
              <p class="feed-text line-clamp-3">{{ item.content }}</p>
              <div class="muted tiny">{{ item.likeCount || 0 }} 有用 · {{ item.replyCount || 0 }} 回复</div>
            </div>
          </div>
        </template>

        <template v-else>
          <router-link :to="`/booklists/${item.id}`" class="list-box">
            <div class="flex-between">
              <strong class="list-title">{{ item.title }}</strong>
              <span class="count-pill">{{ item.itemCount || 0 }} 本 · {{ item.subscribeCount || 0 }} 人订阅</span>
            </div>
            <p class="muted small line-clamp-2">{{ item.description || '书友整理的主题书单' }}</p>
          </router-link>
        </template>
      </article>

      <el-empty v-if="!items.length && !loading" description="还没有关注动态，去书友广场或书评区关注同好吧">
        <el-button type="primary" round @click="router.push('/books')">逛逛书库</el-button>
      </el-empty>
    </div>

    <div v-if="total > size" class="pager">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="size"
        :current-page="current"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BookCover from '@/components/BookCover.vue'
import { getFeed } from '@/api/social'
import { firstChar, timeAgo } from '@/utils/format'
import type { FeedItem } from '@/types'

const router = useRouter()

const type = ref('all')
const items = ref<FeedItem[]>([])
const total = ref(0)
const current = ref(1)
const size = 10
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await getFeed({ type: type.value, current: current.value, size })
    items.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  current.value = 1
  load()
}

function changePage(page: number) {
  current.value = page
  load()
}

onMounted(load)
</script>

<style scoped>
.feed-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 240px;
}

.feed-card {
  padding: 20px 24px;
}

.feed-head {
  margin-bottom: 14px;
}

.feed-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
}

.review-box {
  display: flex;
  gap: 16px;
  padding: 14px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.book-thumb {
  flex-shrink: 0;
}

.book-link {
  font-family: var(--font-serif);
  font-size: 15.5px;
  font-weight: 600;
  color: var(--primary-deep);
}

.book-link:hover {
  text-decoration: underline;
}

.badge-featured {
  font-size: 11px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--accent-soft);
  color: #936426;
}

.feed-text {
  margin: 8px 0;
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.8;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.list-box {
  display: block;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  border-left: 4px solid var(--primary);
  transition: border-color 0.16s ease;
}

.list-box:hover {
  border-color: var(--primary);
}

.list-title {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--ink);
}

.list-box p {
  margin: 6px 0 0;
}

.count-pill {
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--card);
  border: 1px solid var(--line);
  color: var(--muted);
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 26px;
}
</style>
