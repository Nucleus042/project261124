<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>书库</h1>
        <p class="muted small">共 {{ total }} 本 · 支持按书名、作者检索，按分类与评分筛选</p>
      </div>
      <el-button round type="primary" plain @click="router.push('/recommend')">
        <el-icon><Plus /></el-icon>
        推荐一本书
      </el-button>
    </div>

    <div class="card pad filters">
      <el-input
        v-model="keyword"
        class="kw"
        placeholder="书名 / 作者"
        clearable
        @keyup.enter="apply"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-select v-model="categoryId" placeholder="全部分类" clearable class="sel">
        <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
      </el-select>

      <el-select v-model="minScore" placeholder="评分不限" clearable class="sel">
        <el-option label="4.5 分以上" :value="4.5" />
        <el-option label="4.0 分以上" :value="4" />
        <el-option label="3.5 分以上" :value="3.5" />
      </el-select>

      <el-button type="primary" @click="apply">筛选</el-button>
      <el-button text @click="reset">重置</el-button>

      <div class="sort">
        <el-radio-group v-model="sortBy" @change="apply">
          <el-radio-button value="new">最新</el-radio-button>
          <el-radio-button value="hot">最热</el-radio-button>
          <el-radio-button value="score">高分</el-radio-button>
          <el-radio-button value="review">书评多</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div v-loading="loading" class="result">
      <div v-if="books.length" class="book-grid">
        <BookCard v-for="book in books" :key="book.id" :book="book" />
      </div>
      <el-empty v-else-if="!loading" description="没有找到符合条件的书，换个关键词试试" />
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
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BookCard from '@/components/BookCard.vue'
import { getBooks, getCategories } from '@/api/book'
import type { Book, Category } from '@/types'

const route = useRoute()
const router = useRouter()

const books = ref<Book[]>([])
const categories = ref<Category[]>([])
const total = ref(0)
const current = ref(1)
const size = 16
const loading = ref(false)

const keyword = ref('')
const categoryId = ref<number | undefined>(undefined)
const minScore = ref<number | undefined>(undefined)
const sortBy = ref('new')

function readRoute() {
  keyword.value = String(route.query.keyword || '')
  categoryId.value = route.query.categoryId ? Number(route.query.categoryId) : undefined
  minScore.value = route.query.minScore ? Number(route.query.minScore) : undefined
  sortBy.value = String(route.query.sortBy || 'new')
  current.value = route.query.current ? Number(route.query.current) : 1
}

async function load() {
  loading.value = true
  try {
    const data = await getBooks({
      keyword: keyword.value || undefined,
      categoryId: categoryId.value,
      minScore: minScore.value,
      sortBy: sortBy.value,
      current: current.value,
      size
    })
    books.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function apply() {
  router.replace({
    path: '/books',
    query: {
      ...(keyword.value ? { keyword: keyword.value } : {}),
      ...(categoryId.value ? { categoryId: String(categoryId.value) } : {}),
      ...(minScore.value ? { minScore: String(minScore.value) } : {}),
      sortBy: sortBy.value,
      current: '1'
    }
  })
}

function reset() {
  keyword.value = ''
  categoryId.value = undefined
  minScore.value = undefined
  sortBy.value = 'new'
  apply()
}

function changePage(page: number) {
  current.value = page
  router.replace({
    path: '/books',
    query: {
      ...(keyword.value ? { keyword: keyword.value } : {}),
      ...(categoryId.value ? { categoryId: String(categoryId.value) } : {}),
      ...(minScore.value ? { minScore: String(minScore.value) } : {}),
      sortBy: sortBy.value,
      current: String(page)
    }
  })
}

watch(
  () => route.query,
  () => {
    if (route.name !== 'books') return
    readRoute()
    load()
  }
)

onMounted(async () => {
  readRoute()
  categories.value = await getCategories()
  await load()
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
  gap: 12px;
  flex-wrap: wrap;
}

.page-head h1 {
  font-size: 30px;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.kw {
  width: 220px;
}

.sel {
  width: 140px;
}

.sort {
  margin-left: auto;
}

.result {
  min-height: 240px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 32px;
}

@media (max-width: 720px) {
  .kw {
    width: 100%;
  }
  .sort {
    margin-left: 0;
    width: 100%;
    overflow-x: auto;
  }
}
</style>
