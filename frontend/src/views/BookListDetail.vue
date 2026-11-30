<template>
  <div v-if="list" class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/booklists' }">书单广场</el-breadcrumb-item>
      <el-breadcrumb-item>{{ list.title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <section class="card pad head-card">
      <div class="flex-between wrap">
        <div class="grow">
          <div class="flex wrap">
            <h1 class="title">{{ list.title }}</h1>
            <el-tag v-if="list.isPublic === 0" size="small" type="info" effect="plain">私密书单</el-tag>
          </div>
          <p class="muted desc">{{ list.description || '这个书单还没有简介' }}</p>
          <div class="flex meta">
            <el-avatar :size="26" :src="list.avatar || undefined">{{ firstChar(list.nickname) }}</el-avatar>
            <span class="muted small">{{ list.nickname }}</span>
            <span class="muted tiny">· {{ list.itemCount }} 本 · {{ list.subscribeCount }} 人订阅</span>
          </div>
        </div>
        <div class="flex wrap">
          <el-button
            v-if="!isMine"
            :type="list.subscribed ? 'default' : 'primary'"
            round
            @click="toggleSubscribe"
          >
            {{ list.subscribed ? '已订阅' : '订阅书单' }}
          </el-button>
          <template v-else>
            <el-button round plain @click="openEdit">编辑</el-button>
            <el-button round type="danger" plain @click="removeList">删除</el-button>
          </template>
          <el-button v-if="isMine" round type="primary" @click="openAdd">
            <el-icon><Plus /></el-icon>
            添加书籍
          </el-button>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2 class="section-title">书单内容</h2>
        <span class="muted small">共 {{ list.books?.length || 0 }} 本</span>
      </div>

      <div class="card books">
        <div v-for="(item, index) in list.books" :key="item.id" class="book-row">
          <span class="index">{{ String(index + 1).padStart(2, '0') }}</span>
          <router-link :to="`/books/${item.bookId}`" class="thumb">
            <BookCover
              :book="{ title: item.bookTitle, author: item.bookAuthor, cover: item.bookCover }"
              width="58px"
              radius="5px"
            />
          </router-link>
          <div class="grow">
            <router-link :to="`/books/${item.bookId}`" class="book-title">{{ item.bookTitle }}</router-link>
            <div class="muted small">{{ item.bookAuthor }}</div>
            <p v-if="item.note" class="note">{{ item.note }}</p>
          </div>
          <div class="score-box">
            <strong>{{ Number(item.avgScore || 0).toFixed(1) }}</strong>
            <span class="muted tiny">{{ item.reviewCount }} 评</span>
          </div>
          <el-button v-if="isMine" size="small" text type="danger" @click="removeBook(item.bookId)">
            移除
          </el-button>
        </div>

        <el-empty v-if="!list.books || !list.books.length" description="书单还是空的">
          <el-button v-if="isMine" type="primary" @click="openAdd">添加第一本书</el-button>
        </el-empty>
      </div>
    </section>

    <el-dialog v-model="addVisible" title="添加书籍" width="480px">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索书名或作者"
        clearable
        @keyup.enter="searchBooks"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <div class="search-result">
        <div v-if="!searchResult.length" class="muted small empty-tip">
          输入关键词搜索书库中的书籍
        </div>
        <div
          v-for="book in searchResult"
          :key="book.id"
          class="search-item"
          :class="{ active: selectedBook?.id === book.id }"
          @click="selectedBook = book"
        >
          <BookCover :book="book" width="34px" radius="4px" />
          <div class="grow">
            <div class="small">{{ book.title }}</div>
            <div class="muted tiny">{{ book.author }}</div>
          </div>
          <el-icon v-if="selectedBook?.id === book.id" color="#2f6f5f"><Check /></el-icon>
        </div>
      </div>
      <el-input
        v-model="itemNote"
        class="note-input"
        maxlength="255"
        placeholder="推荐语（选填）"
      />
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedBook" @click="addBook">加入书单</el-button>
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
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else class="page loading">
    <el-skeleton :rows="6" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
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
import { firstChar } from '@/utils/format'
import type { Book, BookList } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const list = ref<BookList | null>(null)
const addVisible = ref(false)
const editVisible = ref(false)
const searchKeyword = ref('')
const searchResult = ref<Book[]>([])
const selectedBook = ref<Book | null>(null)
const itemNote = ref('')
const editForm = reactive({ title: '', description: '', publicList: true })

const isMine = computed(() => list.value?.userId === store.userInfo?.id || store.isAdmin)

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
  await updateBookList(list.value.id, {
    title: editForm.title,
    description: editForm.description || undefined,
    isPublic: editForm.publicList ? 1 : 0
  })
  ElMessage.success('已保存')
  editVisible.value = false
  await load()
}

async function removeList() {
  if (!list.value) return
  await ElMessageBox.confirm('删除书单后，书单内的书籍不会被删除，确定继续吗？', '删除书单', {
    type: 'warning'
  })
  await deleteBookList(list.value.id)
  ElMessage.success('书单已删除')
  router.push('/booklists')
}

onMounted(load)
</script>

<style scoped>
.crumb {
  margin-bottom: 16px;
}

.title {
  font-size: 28px;
  margin-right: 8px;
}

.desc {
  margin: 10px 0 12px;
  max-width: 720px;
}

.meta {
  gap: 8px;
}

.books {
  padding: 4px 22px;
}

.book-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px dashed var(--line);
}

.book-row:last-child {
  border-bottom: none;
}

.index {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  color: var(--muted);
  font-size: 15px;
  width: 26px;
}

.book-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 16px;
}

.note {
  margin: 6px 0 0;
  font-size: 13px;
  color: #6c6455;
  background: #f8f5ee;
  display: inline-block;
  padding: 3px 10px;
  border-radius: 6px;
}

.score-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 46px;
}

.score-box strong {
  color: var(--accent);
  font-family: 'Noto Serif SC', 'Songti SC', serif;
}

.search-result {
  margin-top: 12px;
  max-height: 260px;
  overflow-y: auto;
}

.empty-tip {
  padding: 18px 0;
  text-align: center;
}

.search-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 8px;
  cursor: pointer;
}

.search-item:hover,
.search-item.active {
  background: var(--primary-soft);
}

.note-input {
  margin-top: 12px;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 720px) {
  .index {
    display: none;
  }
}
</style>
