<template>
  <div class="page">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">LIBRARY CATALOG</span>
        <h1>书库</h1>
        <p class="page-hero-sub">共收录 {{ total }} 本作品 · 支持多级分类、多维高级筛选与口碑排序</p>
      </div>
      <el-button round type="primary" plain @click="router.push('/recommend')">
        <el-icon><Plus /></el-icon>
        <span>推荐一本书</span>
      </el-button>
    </header>

    <section class="card pad filter-panel">
      <!-- 一级分类 -->
      <div class="cat-strip" role="tablist" aria-label="一级分类">
        <button
          type="button"
          class="cat-pill"
          :class="{ active: categoryId === undefined }"
          @click="selectCategory(undefined)"
        >
          全部分类
        </button>
        <button
          v-for="cat in categoryTree"
          :key="cat.id"
          type="button"
          class="cat-pill"
          :class="{ active: isParentActive(cat) }"
          @click="selectCategory(cat.id)"
        >
          <span>{{ cat.name }}</span>
          <span class="cat-count">{{ cat.bookCount }}</span>
        </button>
      </div>

      <!-- 二级子分类 -->
      <div v-if="activeChildren.length" class="subcat-strip" role="tablist" aria-label="二级子分类">
        <span class="muted tiny subcat-label">细分领域：</span>
        <button
          type="button"
          class="subcat-pill"
          :class="{ active: categoryId === activeParent?.id }"
          @click="selectCategory(activeParent?.id)"
        >
          全部{{ activeParent?.name }}
        </button>
        <button
          v-for="sub in activeChildren"
          :key="sub.id"
          type="button"
          class="subcat-pill"
          :class="{ active: categoryId === sub.id }"
          @click="selectCategory(sub.id)"
        >
          {{ sub.name }} ({{ sub.bookCount }})
        </button>
      </div>

      <!-- 主筛选行 -->
      <div class="filters">
        <el-input
          v-model="keyword"
          class="kw"
          placeholder="搜索书名或作者…"
          clearable
          @keyup.enter="apply"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-select v-model="minScore" placeholder="最低评分" clearable class="sel" @change="apply">
          <el-option label="4.5 分以上" :value="4.5" />
          <el-option label="4.0 分以上" :value="4" />
          <el-option label="3.5 分以上" :value="3.5" />
          <el-option label="3.0 分以上" :value="3" />
        </el-select>

        <el-button type="primary" round @click="apply">筛选</el-button>
        <el-button round plain @click="advancedOpen = !advancedOpen">
          <el-icon><Filter /></el-icon>
          <span>{{ advancedOpen ? '收起高级筛选' : '高级筛选' }}</span>
        </el-button>
        <el-button v-if="hasAnyFilter" text @click="reset">重置全部</el-button>

        <div class="sort">
          <el-radio-group v-model="sortBy" size="small" @change="apply">
            <el-radio-button value="new">最新</el-radio-button>
            <el-radio-button value="hot">最热</el-radio-button>
            <el-radio-button value="score">高分</el-radio-button>
            <el-radio-button value="review">书评多</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <!-- 高级筛选折叠面板 -->
      <div v-if="advancedOpen" class="adv-panel">
        <div class="adv-grid">
          <div class="adv-item">
            <label class="tiny muted">作者名</label>
            <el-input v-model="author" placeholder="按作者筛选…" clearable @keyup.enter="apply" />
          </div>
          <div class="adv-item">
            <label class="tiny muted">最高评分上限</label>
            <el-select v-model="maxScore" placeholder="不限" clearable style="width: 100%" @change="apply">
              <el-option label="5.0 分以下" :value="5" />
              <el-option label="4.5 分以下" :value="4.5" />
              <el-option label="4.0 分以下" :value="4" />
            </el-select>
          </div>
          <div class="adv-item">
            <label class="tiny muted">最少书评数</label>
            <el-select v-model="minReviews" placeholder="不限" clearable style="width: 100%" @change="apply">
              <el-option label="至少 1 篇" :value="1" />
              <el-option label="至少 3 篇" :value="3" />
              <el-option label="至少 5 篇" :value="5" />
            </el-select>
          </div>
          <div class="adv-item">
            <label class="tiny muted">最少标记人数</label>
            <el-select v-model="minMarks" placeholder="不限" clearable style="width: 100%" @change="apply">
              <el-option label="至少 1 人" :value="1" />
              <el-option label="至少 5 人" :value="5" />
              <el-option label="至少 10 人" :value="10" />
            </el-select>
          </div>
          <div class="adv-item">
            <label class="tiny muted">入库时间</label>
            <el-select v-model="timeRange" placeholder="全部时间" clearable style="width: 100%" @change="apply">
              <el-option label="近 7 天" value="7d" />
              <el-option label="近 30 天" value="30d" />
              <el-option label="近 90 天" value="90d" />
            </el-select>
          </div>
          <div class="adv-item adv-check">
            <el-checkbox v-model="hasSource" @change="apply">仅看含外部来源链接</el-checkbox>
          </div>
        </div>
      </div>
    </section>

    <div v-loading="loading" class="result">
      <div v-if="books.length" class="book-grid">
        <BookCard v-for="book in books" :key="book.id" :book="book" />
      </div>
      <el-empty v-else-if="!loading" description="没有找到符合条件的书，换个筛选条件试试" />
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
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BookCard from '@/components/BookCard.vue'
import { getBooks, getCategoryTree } from '@/api/book'
import type { Book, CategoryTree } from '@/types'

const route = useRoute()
const router = useRouter()

const books = ref<Book[]>([])
const categoryTree = ref<CategoryTree[]>([])
const total = ref(0)
const current = ref(1)
const size = 16
const loading = ref(false)
const advancedOpen = ref(false)

const keyword = ref('')
const author = ref('')
const categoryId = ref<number | undefined>(undefined)
const minScore = ref<number | undefined>(undefined)
const maxScore = ref<number | undefined>(undefined)
const minReviews = ref<number | undefined>(undefined)
const minMarks = ref<number | undefined>(undefined)
const timeRange = ref<string | undefined>(undefined)
const hasSource = ref(false)
const sortBy = ref('new')

const activeParent = computed(() => {
  if (categoryId.value === undefined) return null
  for (const p of categoryTree.value) {
    if (p.id === categoryId.value) return p
    if (p.children?.some((c) => c.id === categoryId.value)) return p
  }
  return null
})

const activeChildren = computed(() => activeParent.value?.children || [])

const hasAnyFilter = computed(
  () =>
    !!keyword.value ||
    !!author.value ||
    categoryId.value !== undefined ||
    minScore.value !== undefined ||
    maxScore.value !== undefined ||
    minReviews.value !== undefined ||
    minMarks.value !== undefined ||
    !!timeRange.value ||
    hasSource.value ||
    sortBy.value !== 'new'
)

function isParentActive(cat: CategoryTree) {
  return categoryId.value === cat.id || cat.children?.some((c) => c.id === categoryId.value)
}

function readRoute() {
  keyword.value = String(route.query.keyword || '')
  author.value = String(route.query.author || '')
  categoryId.value = route.query.categoryId ? Number(route.query.categoryId) : undefined
  minScore.value = route.query.minScore ? Number(route.query.minScore) : undefined
  maxScore.value = route.query.maxScore ? Number(route.query.maxScore) : undefined
  minReviews.value = route.query.minReviews ? Number(route.query.minReviews) : undefined
  minMarks.value = route.query.minMarks ? Number(route.query.minMarks) : undefined
  timeRange.value = route.query.timeRange ? String(route.query.timeRange) : undefined
  hasSource.value = route.query.hasSource === 'true'
  sortBy.value = String(route.query.sortBy || 'new')
  current.value = route.query.current ? Number(route.query.current) : 1
  if (author.value || maxScore.value || minReviews.value || minMarks.value || timeRange.value || hasSource.value) {
    advancedOpen.value = true
  }
}

async function load() {
  loading.value = true
  try {
    const data = await getBooks({
      keyword: keyword.value || undefined,
      author: author.value || undefined,
      categoryId: categoryId.value,
      minScore: minScore.value,
      maxScore: maxScore.value,
      minReviews: minReviews.value,
      minMarks: minMarks.value,
      timeRange: timeRange.value || undefined,
      hasSource: hasSource.value ? true : undefined,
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

function selectCategory(id?: number) {
  categoryId.value = id
  apply()
}

function buildQuery(page: number) {
  return {
    ...(keyword.value ? { keyword: keyword.value } : {}),
    ...(author.value ? { author: author.value } : {}),
    ...(categoryId.value !== undefined ? { categoryId: String(categoryId.value) } : {}),
    ...(minScore.value !== undefined ? { minScore: String(minScore.value) } : {}),
    ...(maxScore.value !== undefined ? { maxScore: String(maxScore.value) } : {}),
    ...(minReviews.value !== undefined ? { minReviews: String(minReviews.value) } : {}),
    ...(minMarks.value !== undefined ? { minMarks: String(minMarks.value) } : {}),
    ...(timeRange.value ? { timeRange: timeRange.value } : {}),
    ...(hasSource.value ? { hasSource: 'true' } : {}),
    sortBy: sortBy.value,
    current: String(page)
  }
}

function apply() {
  router.replace({ path: '/books', query: buildQuery(1) })
}

function reset() {
  keyword.value = ''
  author.value = ''
  categoryId.value = undefined
  minScore.value = undefined
  maxScore.value = undefined
  minReviews.value = undefined
  minMarks.value = undefined
  timeRange.value = undefined
  hasSource.value = false
  sortBy.value = 'new'
  apply()
}

function changePage(page: number) {
  current.value = page
  router.replace({ path: '/books', query: buildQuery(page) })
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
  categoryTree.value = await getCategoryTree()
  await load()
})
</script>

<style scoped>
.filter-panel {
  margin-bottom: 26px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cat-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--line);
}

.cat-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid var(--line);
  background: var(--paper-soft);
  color: var(--ink-soft);
  border-radius: 999px;
  padding: 5px 14px;
  font-size: 13px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s ease;
}

.cat-pill:hover {
  border-color: var(--primary);
  color: var(--primary-deep);
}

.cat-pill.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
  font-weight: 500;
  box-shadow: 0 3px 10px rgba(36, 92, 79, 0.22);
}

.cat-count {
  font-size: 11px;
  opacity: 0.78;
}

.subcat-strip {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  padding: 8px 12px;
  border-radius: 10px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.subcat-label {
  margin-right: 4px;
}

.subcat-pill {
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-soft);
  border-radius: 999px;
  padding: 3px 11px;
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.16s ease;
}

.subcat-pill:hover {
  background: var(--card);
  border-color: var(--line);
  color: var(--primary);
}

.subcat-pill.active {
  background: var(--primary-soft);
  border-color: rgba(36, 92, 79, 0.3);
  color: var(--primary-deep);
  font-weight: 600;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.kw {
  width: 230px;
}

.sel {
  width: 132px;
}

.sort {
  margin-left: auto;
}

.adv-panel {
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.adv-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px 14px;
  align-items: end;
}

.adv-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.adv-check {
  padding-bottom: 6px;
}

.result {
  min-height: 260px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 34px;
}

@media (max-width: 760px) {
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
