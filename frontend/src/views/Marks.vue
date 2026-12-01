<template>
  <div class="page">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">READING LOG</span>
        <h1>我的标记</h1>
        <p class="page-hero-sub">共 {{ total }} 本记录 · 想读、在读与读过的每本书都在这里</p>
      </div>
      <el-button round plain @click="router.push('/books')">去书库找书</el-button>
    </header>

    <el-tabs v-model="activeTab" class="tabs" @tab-change="onTabChange">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="想读" name="1" />
      <el-tab-pane label="在读" name="2" />
      <el-tab-pane label="读过" name="3" />
    </el-tabs>

    <div v-loading="loading" class="card pad list">
      <div v-for="item in marks" :key="item.id" class="mark-row">
        <router-link :to="`/books/${item.bookId}`" class="cover-link">
          <BookCover
            :book="{ title: item.bookTitle, author: item.bookAuthor, cover: item.bookCover }"
            width="68px"
            radius="6px"
          />
        </router-link>
        <div class="grow">
          <router-link :to="`/books/${item.bookId}`" class="book-title">{{ item.bookTitle }}</router-link>
          <div class="muted small">{{ item.bookAuthor }}</div>
          <div class="muted tiny">评分 {{ Number(item.avgScore || 0).toFixed(1) }} · {{ item.reviewCount }} 条书评</div>
        </div>

        <div class="status-pills" role="group" aria-label="切换阅读状态">
          <button
            v-for="s in [1, 2, 3]"
            :key="s"
            type="button"
            class="s-pill"
            :class="{ active: item.status === s }"
            @click="item.status !== s && changeMark(item.bookId, s)"
          >
            {{ markText[s] }}
          </button>
        </div>

        <el-button size="small" text type="danger" @click="remove(item.bookId)">取消</el-button>
      </div>

      <el-empty v-if="!marks.length && !loading" description="还没有标记，去书库挑一本吧" />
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
import { ElMessage, ElMessageBox } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import { getMyMarks, removeMark, setMark } from '@/api/mark'
import { markText } from '@/utils/format'
import type { BookMarkItem } from '@/types'

const router = useRouter()
const marks = ref<BookMarkItem[]>([])
const activeTab = ref('all')
const total = ref(0)
const current = ref(1)
const size = 10
const loading = ref(false)

function currentStatus() {
  return activeTab.value === 'all' ? undefined : Number(activeTab.value)
}

async function load() {
  loading.value = true
  try {
    const data = await getMyMarks({ status: currentStatus(), current: current.value, size })
    marks.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  current.value = 1
  load()
}

function changePage(page: number) {
  current.value = page
  load()
}

async function changeMark(bookId: number, status: number) {
  await setMark(bookId, status)
  ElMessage.success(`已标记为「${markText[status]}」`)
  await load()
}

async function remove(bookId: number) {
  await ElMessageBox.confirm('确定取消这本书的标记吗？', '取消标记', { type: 'warning' })
  await removeMark(bookId)
  ElMessage.success('已取消标记')
  await load()
}

onMounted(load)
</script>

<style scoped>
.tabs {
  margin-bottom: 10px;
}

.list {
  min-height: 220px;
}

.mark-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 6px;
  border-bottom: 1px dashed var(--line);
  flex-wrap: wrap;
}

.mark-row:last-child {
  border-bottom: none;
}

.cover-link {
  flex-shrink: 0;
}

.book-title {
  font-family: var(--font-serif);
  font-size: 16.5px;
  font-weight: 600;
  color: var(--ink);
}

.book-title:hover {
  color: var(--primary);
}

.status-pills {
  display: inline-flex;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 3px;
  gap: 2px;
}

.s-pill {
  border: none;
  background: transparent;
  color: var(--muted);
  font-family: inherit;
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.s-pill:hover {
  color: var(--ink);
}

.s-pill.active {
  background: var(--primary);
  color: #fff;
  font-weight: 500;
  cursor: default;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
