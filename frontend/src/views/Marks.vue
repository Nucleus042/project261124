<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>我的标记</h1>
        <p class="muted small">想读、在读、读过的书都在这里</p>
      </div>
      <el-button round plain @click="router.push('/books')">去书库找书</el-button>
    </div>

    <el-tabs v-model="activeTab" class="tabs" @tab-change="onTabChange">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="想读" name="1" />
      <el-tab-pane label="在读" name="2" />
      <el-tab-pane label="读过" name="3" />
    </el-tabs>

    <div v-loading="loading" class="card pad list">
      <div v-for="item in marks" :key="item.id" class="mark-row">
        <router-link :to="`/books/${item.bookId}`" class="cover-link">
          <BookCover :book="{ title: item.bookTitle, author: item.bookAuthor, cover: item.bookCover }" width="72px" radius="6px" />
        </router-link>
        <div class="grow">
          <router-link :to="`/books/${item.bookId}`" class="book-title">{{ item.bookTitle }}</router-link>
          <div class="muted small">{{ item.bookAuthor }}</div>
          <div class="muted tiny">评分 {{ Number(item.avgScore || 0).toFixed(1) }} · {{ item.reviewCount }} 条书评</div>
        </div>
        <el-tag :type="tagType(item.status)" effect="plain">{{ markText[item.status] }}</el-tag>
        <div class="actions">
          <el-dropdown trigger="click" @command="(status: number) => changeMark(item.bookId, status)">
            <el-button size="small" text>改状态</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :command="1">想读</el-dropdown-item>
                <el-dropdown-item :command="2">在读</el-dropdown-item>
                <el-dropdown-item :command="3">读过</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button size="small" text type="danger" @click="remove(item.bookId)">取消</el-button>
        </div>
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

function tagType(status: number) {
  return status === 1 ? 'info' : status === 2 ? 'warning' : 'success'
}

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
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 10px;
  gap: 12px;
}

.page-head h1 {
  font-size: 30px;
}

.tabs {
  margin-bottom: 6px;
}

.list {
  min-height: 200px;
}

.mark-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--line);
}

.mark-row:last-child {
  border-bottom: none;
}

.cover-link {
  flex-shrink: 0;
}

.book-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 16px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
