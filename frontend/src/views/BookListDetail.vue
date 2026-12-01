<template>
  <div v-if="list" class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/booklists' }">书单广场</el-breadcrumb-item>
      <el-breadcrumb-item>{{ list.title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <section class="card head-card" :style="headStyle">
      <div class="head-accent" :style="{ background: coverAccent(list.title) }"></div>
      <div class="head-body flex-between wrap">
        <div class="grow">
          <div class="flex wrap">
            <span class="kicker">BOOKLIST</span>
            <el-tag v-if="list.isPublic === 0" size="small" type="info" effect="plain">私密书单</el-tag>
          </div>
          <h1 class="title">{{ list.title }}</h1>
          <p class="muted desc">{{ list.description || '这个书单还没有简介' }}</p>
          <div class="flex wrap meta">
            <router-link :to="`/users/${list.userId}`" class="flex">
              <el-avatar :size="28" :src="list.avatar || undefined" class="creator-avatar">
                {{ firstChar(list.nickname) }}
              </el-avatar>
              <span class="small creator-name user-link">{{ list.nickname }}</span>
            </router-link>
            <span v-if="list.authorLevel" class="level-pill">
              Lv.{{ list.authorLevel }} {{ list.authorLevelName }}
            </span>
            <span class="pill-stat">{{ list.itemCount }} 本收录</span>
            <span class="pill-stat">{{ list.subscribeCount }} 人订阅</span>
          </div>
        </div>
        <div class="flex wrap">
          <el-button
            v-if="!isOwner"
            :type="list.subscribed ? 'default' : 'primary'"
            round
            @click="toggleSubscribe"
          >
            {{ list.subscribed ? '已订阅' : '订阅书单' }}
          </el-button>
          <el-button
            v-if="store.isLogin && !isOwner"
            round
            plain
            @click="reportVisible = true"
          >
            举报书单
          </el-button>
          <template v-if="canManage">
            <el-button round plain @click="openEdit">编辑信息</el-button>
            <el-button round type="danger" plain @click="removeList">删除书单</el-button>
            <el-button round type="primary" @click="openAdd">
              <el-icon><Plus /></el-icon>
              <span>添加书籍</span>
            </el-button>
          </template>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">CURATED BOOKS</span>
          <h2 class="section-title">书单目录</h2>
        </div>
        <span class="muted small">共 {{ list.books?.length || 0 }} 本</span>
      </div>

      <div class="card books">
        <div v-for="(item, index) in list.books" :key="item.id" class="book-row">
          <span class="index">{{ String(index + 1).padStart(2, '0') }}</span>
          <router-link :to="`/books/${item.bookId}`" class="thumb">
            <BookCover
              :book="{ title: item.bookTitle, author: item.bookAuthor, cover: item.bookCover }"
              width="62px"
              radius="6px"
            />
          </router-link>
          <div class="grow">
            <router-link :to="`/books/${item.bookId}`" class="book-title">{{ item.bookTitle }}</router-link>
            <div class="muted small">{{ item.bookAuthor }}</div>
            <blockquote v-if="item.note" class="note">“{{ item.note }}”</blockquote>
          </div>
          <div class="score-box">
            <strong>{{ Number(item.avgScore || 0).toFixed(1) }}</strong>
            <span class="muted tiny">{{ item.reviewCount }} 评</span>
          </div>
          <el-button v-if="canManage" size="small" text type="danger" @click="removeBook(item.bookId)">
            移除
          </el-button>
        </div>

        <el-empty v-if="!list.books || !list.books.length" description="书单还是空的">
          <el-button v-if="canManage" type="primary" round @click="openAdd">添加第一本书</el-button>
        </el-empty>
      </div>
    </section>

    <ReportDialog
      v-if="reportVisible && list"
      v-model="reportVisible"
      target-type="book_list"
      :target-id="list.id"
      :target-title="list.title"
    />

    <el-dialog v-model="addVisible" title="添加书籍到书单" width="500px">
      <div class="flex">
        <el-input
          v-model="searchKeyword"
          placeholder="输入书名或作者，回车搜索…"
          clearable
          class="grow"
          @keyup.enter="searchBooks"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" plain @click="searchBooks">搜索</el-button>
      </div>
      <div class="search-result">
        <div v-if="!searchResult.length" class="muted small empty-tip">
          输入关键词并按回车，从书库检索要加入的书籍
        </div>
        <div
          v-for="book in searchResult"
          :key="book.id"
          class="search-item"
          :class="{ active: selectedBook?.id === book.id }"
          @click="selectedBook = book"
        >
          <BookCover :book="book" width="38px" radius="5px" />
          <div class="grow">
            <div class="small search-title">{{ book.title }}</div>
            <div class="muted tiny">{{ book.author }}</div>
          </div>
          <el-icon v-if="selectedBook?.id === book.id" color="#245c4f"><Check /></el-icon>
        </div>
      </div>
      <el-input
        v-model="itemNote"
        class="note-input"
        maxlength="255"
        placeholder="写一句推荐语（选填）"
      />
      <template #footer>
        <el-button round @click="addVisible = false">取消</el-button>
        <el-button round type="primary" :disabled="!selectedBook" @click="addBook">加入书单</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑书单" width="440px">
      <el-form label-position="top">
        <el-form-item label="书单名称">
          <el-input v-model="editForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="500" />
        </el-form-item>
        <el-form-item label="可见性">
          <el-switch v-model="editForm.publicList" active-text="公开" inactive-text="私密" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="editVisible = false">取消</el-button>
        <el-button round type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else class="page loading">
    <el-skeleton :rows="6" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import ReportDialog from '@/components/ReportDialog.vue'
import {
  addBookToBookList,
  deleteBookList,
  getBookList,
  removeBookFromBookList,
  subscribeBookList,
  updateBookList
} from '@/api/booklist'
import { getBooks } from '@/api/book'
import { useUserStore } from '@/stores/user'
import { coverAccent, firstChar } from '@/utils/format'
import type { Book, BookList } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const list = ref<BookList | null>(null)
const addVisible = ref(false)
const editVisible = ref(false)
const reportVisible = ref(false)
const searchKeyword = ref('')
const searchResult = ref<Book[]>([])
const selectedBook = ref<Book | null>(null)
const itemNote = ref('')
const editForm = reactive({ title: '', description: '', publicList: true })

const isOwner = computed(() => store.isLogin && list.value?.userId === store.userInfo?.id)
const canManage = computed(() => store.isLogin && (list.value?.userId === store.userInfo?.id || store.isAdmin))

const headStyle = computed(() => {
  if (!list.value) return {}
  const accent = coverAccent(list.value.title)
  return {
    background: `radial-gradient(circle at 95% 20%, ${accent}14, transparent 48%), var(--card)`
  }
})

async function load() {
  list.value = await getBookList(route.params.id as string)
}

async function toggleSubscribe() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (list.value) {
    const data = await subscribeBookList(list.value.id)
    list.value.subscribed = data.subscribed
    list.value.subscribeCount = data.subscribeCount
  }
}

function openAdd() {
  addVisible.value = true
  searchKeyword.value = ''
  searchResult.value = []
  selectedBook.value = null
  itemNote.value = ''
}

async function searchBooks() {
  if (!searchKeyword.value.trim()) return
  const data = await getBooks({ keyword: searchKeyword.value.trim(), current: 1, size: 8 })
  searchResult.value = data.records
}

async function addBook() {
  if (!list.value || !selectedBook.value) return
  await addBookToBookList(list.value.id, { bookId: selectedBook.value.id, note: itemNote.value || undefined })
  ElMessage.success('已加入书单')
  addVisible.value = false
  await load()
}

async function removeBook(bookId: number) {
  if (!list.value) return
  await ElMessageBox.confirm('确定从书单中移除这本书吗？', '移除书籍', { type: 'warning' })
  await removeBookFromBookList(list.value.id, bookId)
  ElMessage.success('已移除')
  await load()
}

function openEdit() {
  if (!list.value) return
  editForm.title = list.value.title
  editForm.description = list.value.description || ''
  editForm.publicList = list.value.isPublic === 1
  editVisible.value = true
}

async function saveEdit() {
  if (!list.value) return
  if (!editForm.title.trim()) {
    ElMessage.warning('请输入书单名称')
    return
  }
  await updateBookList(list.value.id, {
    title: editForm.title.trim(),
    description: editForm.description || undefined,
    isPublic: editForm.publicList ? 1 : 0
  })
  ElMessage.success('已保存')
  editVisible.value = false
  await load()
}

async function removeList() {
  if (!list.value) return
  try {
    await ElMessageBox.confirm('删除书单后，书单内的书籍不会被删除，确定继续吗？', '删除书单', {
      type: 'warning'
    })
  } catch {
    return
  }
  await deleteBookList(list.value.id)
  ElMessage.success('书单已删除')
  router.push('/booklists')
}

watch(
  () => route.params.id,
  (val) => {
    if (route.name === 'booklist-detail' && val) {
      load()
    }
  }
)

onMounted(load)
</script>

<style scoped>
.crumb {
  margin-bottom: 18px;
}

.head-card {
  display: flex;
  overflow: hidden;
  margin-bottom: 34px;
}

.head-accent {
  width: 7px;
  flex-shrink: 0;
}

.head-body {
  flex: 1;
  min-width: 0;
  padding: 26px 28px;
  align-items: flex-start;
  gap: 20px;
}

.kicker {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: var(--accent);
}

.title {
  font-size: 30px;
  margin: 4px 0 0;
  line-height: 1.3;
}

.desc {
  margin: 10px 0 16px;
  max-width: 740px;
  line-height: 1.8;
}

.meta {
  gap: 10px;
}

.creator-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-size: 12px;
  font-weight: 600;
}

.creator-name {
  font-weight: 500;
  color: var(--ink);
}

.pill-stat {
  font-size: 12px;
  color: var(--muted);
  background: var(--paper-soft);
  border: 1px solid var(--line);
  padding: 2px 10px;
  border-radius: 999px;
}

.books {
  padding: 6px 24px;
}

.book-row {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 18px 0;
  border-bottom: 1px dashed var(--line);
}

.book-row:last-child {
  border-bottom: none;
}

.index {
  font-family: var(--font-serif);
  color: var(--accent);
  font-size: 18px;
  font-weight: 600;
  width: 30px;
  flex-shrink: 0;
}

.book-title {
  font-family: var(--font-serif);
  font-size: 16.5px;
  font-weight: 600;
  color: var(--ink);
  transition: color 0.16s ease;
}

.book-title:hover {
  color: var(--primary);
}

.note {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--ink-soft);
  background: var(--paper-soft);
  border-left: 3px solid var(--accent);
  padding: 5px 12px;
  border-radius: 0 8px 8px 0;
}

.score-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 54px;
  padding: 6px 10px;
  border-radius: 10px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.score-box strong {
  color: var(--accent);
  font-family: var(--font-serif);
  font-size: 17px;
  line-height: 1.2;
}

.search-result {
  margin-top: 12px;
  max-height: 260px;
  overflow-y: auto;
}

.empty-tip {
  padding: 20px 0;
  text-align: center;
}

.search-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 10px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.15s ease;
}

.search-item:hover,
.search-item.active {
  background: var(--primary-soft);
}

.search-title {
  font-family: var(--font-serif);
  font-weight: 600;
}

.note-input {
  margin-top: 12px;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 720px) {
  .head-body {
    padding: 20px;
  }
  .title {
    font-size: 24px;
  }
  .index {
    display: none;
  }
}
</style>
