<template>
  <div v-if="book" class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/books' }">书库</el-breadcrumb-item>
      <el-breadcrumb-item>{{ book.title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <section class="detail card">
      <div class="cover-col">
        <BookCover :book="book" width="184px" radius="12px" />
        <div class="counts">
          <div>
            <strong>{{ book.wantCount }}</strong>
            <span>想读</span>
          </div>
          <div>
            <strong>{{ book.readingCount }}</strong>
            <span>在读</span>
          </div>
          <div>
            <strong>{{ book.readCount }}</strong>
            <span>读过</span>
          </div>
          <div>
            <strong>{{ book.listCount }}</strong>
            <span>书单</span>
          </div>
        </div>
      </div>

      <div class="info-col">
        <div class="flex-between wrap">
          <div>
            <h1 class="title">{{ book.title }}</h1>
            <p class="author">{{ book.author }} 著</p>
          </div>
          <el-tag v-if="book.status === 0" type="info" effect="plain">已下架</el-tag>
        </div>

        <div class="rate-row">
          <el-rate :model-value="Number(book.avgScore || 0)" disabled allow-half />
          <strong class="score">{{ Number(book.avgScore || 0).toFixed(1) }}</strong>
          <span class="muted small">{{ book.reviewCount }} 人评价</span>
          <span class="muted small">·</span>
          <span class="muted small">{{ book.markCount }} 人标记</span>
        </div>

        <div class="tags">
          <router-link
            v-if="book.categoryName"
            class="tag"
            :to="{ path: '/books', query: { categoryId: book.categoryId } }"
          >
            {{ book.categoryName }}
          </router-link>
          <span v-if="book.createTime" class="muted tiny">上架于 {{ formatDate(book.createTime) }}</span>
        </div>

        <p class="intro">{{ book.intro || '暂无简介' }}</p>

        <div class="mark-row">
          <span class="muted small">标记：</span>
          <el-button
            v-for="s in [1, 2, 3]"
            :key="s"
            round
            size="small"
            :type="book.myMark === s ? 'primary' : 'default'"
            @click="toggleMark(s)"
          >
            {{ markText[s] }}
          </el-button>
          <el-button round size="small" plain :disabled="!store.isLogin" @click="openListDialog">
            <el-icon><Collection /></el-icon>
            加入书单
          </el-button>
          <el-button
            v-if="isSafeHttpUrl(book.sourceUrl)"
            round
            size="small"
            text
            tag="a"
            :href="book.sourceUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            来源链接 ↗
          </el-button>
        </div>
        <p class="muted tiny note">
          平台仅收录书籍元数据，来源链接用于跳转到外部站点查看详情，不存储、不传播正文。
        </p>
      </div>
    </section>

    <section class="section review-section">
      <div class="section-head">
        <div>
          <h2 class="section-title">书评</h2>
          <p class="section-sub">写下你的阅读感受，长评有机会被加精展示</p>
        </div>
        <el-radio-group v-model="reviewSort" size="small" @change="reloadReviews">
          <el-radio-button value="time">最新</el-radio-button>
          <el-radio-button value="hot">最热</el-radio-button>
          <el-radio-button value="long">长评</el-radio-button>
          <el-radio-button value="short">短评</el-radio-button>
          <el-radio-button value="featured">加精</el-radio-button>
        </el-radio-group>
      </div>

      <div class="card pad">
        <div class="review-form">
          <div v-if="store.isLogin" class="flex-between wrap">
            <div class="flex">
              <el-avatar :size="34" :src="store.userInfo?.avatar || undefined">
                {{ firstChar(store.displayName) }}
              </el-avatar>
              <div>
                <strong>{{ store.displayName }}</strong>
                <div class="muted tiny">{{ myReview ? '你已评价过本书，可继续修改' : '来给这本书打个分' }}</div>
              </div>
            </div>
            <el-rate v-model="reviewForm.score" show-text :texts="['很差', '较差', '还行', '推荐', '力荐']" />
          </div>
          <el-input
            v-model="reviewForm.content"
            type="textarea"
            :rows="3"
            maxlength="5000"
            show-word-limit
            :placeholder="store.isLogin ? '说说这本书打动你（或劝退你）的地方…' : '登录后即可发表书评'"
            :disabled="!store.isLogin"
            class="review-input"
          />
          <div class="flex-between">
            <span class="muted tiny">内容需 5-5000 字，同一本书可以修改自己的书评</span>
            <el-button
              v-if="store.isLogin"
              type="primary"
              round
              :loading="submitting"
              @click="submitReview"
            >
              {{ myReview ? '更新书评' : '发表书评' }}
            </el-button>
            <el-button v-else type="primary" round @click="router.push('/login')">去登录</el-button>
          </div>
        </div>

        <el-divider />

        <div v-loading="reviewLoading">
          <ReviewItem
            v-for="review in reviews"
            :key="review.id"
            :review="review"
            :can-manage="canManage(review)"
            @deleted="onReviewDeleted"
            @updated="reloadReviews"
          />
          <el-empty v-if="!reviews.length && !reviewLoading" description="还没有书评，来做第一个写评的人" />
          <div v-if="reviewTotal > reviewSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="reviewTotal"
              :page-size="reviewSize"
              :current-page="reviewPage"
              @current-change="changeReviewPage"
            />
          </div>
        </div>
      </div>
    </section>

    <section v-if="lists.length" class="section">
      <div class="section-head">
        <h2 class="section-title">收录该书单</h2>
        <router-link to="/booklists" class="muted small">逛书单广场 →</router-link>
      </div>
      <div class="list-grid">
        <router-link v-for="list in lists" :key="list.id" :to="`/booklists/${list.id}`" class="list-card card pad">
          <div class="flex-between">
            <strong>{{ list.title }}</strong>
            <el-tag size="small" effect="plain">{{ list.itemCount }} 本</el-tag>
          </div>
          <p class="muted small line-clamp-2">{{ list.description }}</p>
          <span class="muted tiny">by {{ list.nickname }}</span>
        </router-link>
      </div>
    </section>

    <el-dialog v-model="listDialog" title="加入书单" width="420px">
      <el-form label-position="top">
        <el-form-item label="选择书单">
          <el-select v-model="selectedListId" placeholder="请选择我的书单" style="width: 100%">
            <el-option v-for="list in myLists" :key="list.id" :label="list.title" :value="list.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="推荐语（选填）">
          <el-input v-model="listNote" maxlength="255" placeholder="为什么把这本书放进书单？" />
        </el-form-item>
        <el-alert v-if="!myLists.length" type="info" :closable="false" title="你还没有书单">
          <router-link to="/booklists" class="muted small">去书单广场创建一个 →</router-link>
        </el-alert>
      </el-form>
      <template #footer>
        <el-button @click="listDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedListId" @click="addToList">加入</el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else-if="loading" class="page loading">
    <el-skeleton :rows="8" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import ReviewItem from '@/components/ReviewItem.vue'
import { getBook } from '@/api/book'
import { getMyBookReview, getReviews, saveReview } from '@/api/review'
import { getBookLists, getMyBookLists, addBookToBookList } from '@/api/booklist'
import { removeMark, setMark } from '@/api/mark'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate, isSafeHttpUrl, markText } from '@/utils/format'
import type { BookDetail, BookList, Review } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const book = ref<BookDetail | null>(null)
const loading = ref(true)
const reviews = ref<Review[]>([])
const myReview = ref<Review | null>(null)
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewSize = 5
const reviewSort = ref('time')
const reviewLoading = ref(false)
const submitting = ref(false)
const reviewForm = reactive({ score: 5, content: '' })

const lists = ref<BookList[]>([])
const listDialog = ref(false)
const myLists = ref<BookList[]>([])
const selectedListId = ref<number | undefined>(undefined)
const listNote = ref('')

const bookId = computed(() => Number(route.params.id))

function canManage(review: Review) {
  return store.isLogin && (store.isAdmin || review.userId === store.userInfo?.id)
}

async function loadBook() {
  loading.value = true
  try {
    book.value = await getBook(bookId.value)
  } finally {
    loading.value = false
  }
}

async function loadMyReview() {
  if (!store.isLogin) {
    myReview.value = null
    return
  }
  const mine = await getMyBookReview(bookId.value)
  myReview.value = mine
  if (mine) {
    reviewForm.score = mine.score
    reviewForm.content = mine.content
  } else {
    reviewForm.score = 5
    reviewForm.content = ''
  }
}

async function reloadReviews() {
  reviewPage.value = 1
  await loadReviews()
}

async function loadReviews() {
  reviewLoading.value = true
  try {
    const data = await getReviews({
      bookId: bookId.value,
      sortBy: reviewSort.value,
      current: reviewPage.value,
      size: reviewSize
    })
    reviews.value = data.records
    reviewTotal.value = data.total
  } finally {
    reviewLoading.value = false
  }
}

function changeReviewPage(page: number) {
  reviewPage.value = page
  loadReviews()
}

async function toggleMark(status: number) {
  if (!store.isLogin) {
    ElMessage.warning('登录后才能标记书籍')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (book.value?.myMark === status) {
    await removeMark(bookId.value)
    ElMessage.success('已取消标记')
  } else {
    await setMark(bookId.value, status)
    ElMessage.success(`已标记为「${markText[status]}」`)
  }
  await loadBook()
}

async function submitReview() {
  if (!store.isLogin) return
  if (reviewForm.content.trim().length < 5) {
    ElMessage.warning('书评内容至少 5 个字')
    return
  }
  submitting.value = true
  try {
    const isUpdating = !!myReview.value
    await saveReview({ bookId: bookId.value, score: reviewForm.score, content: reviewForm.content.trim() })
    ElMessage.success(isUpdating ? '书评已更新' : '书评发表成功')
    await Promise.all([loadReviews(), loadMyReview(), loadBook()])
  } finally {
    submitting.value = false
  }
}

async function onReviewDeleted() {
  await Promise.all([loadReviews(), loadMyReview(), loadBook()])
}

async function openListDialog() {
  if (!store.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  const data = await getMyBookLists({ current: 1, size: 100 })
  myLists.value = data.records
  selectedListId.value = data.records[0]?.id
  listNote.value = ''
  listDialog.value = true
}

async function addToList() {
  if (!selectedListId.value) return
  await addBookToBookList(selectedListId.value, { bookId: bookId.value, note: listNote.value || undefined })
  ElMessage.success('已加入书单')
  listDialog.value = false
  await loadLists()
}

async function loadLists() {
  const data = await getBookLists({ bookId: bookId.value, current: 1, size: 6 })
  lists.value = data.records
}

onMounted(async () => {
  await loadBook()
  await Promise.all([loadReviews(), loadMyReview(), loadLists()])
})
</script>

<style scoped>
.crumb {
  margin-bottom: 16px;
}

.detail {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  gap: 30px;
  padding: 28px;
}

.cover-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 18px;
}

.counts {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
  width: 100%;
  text-align: center;
}

.counts strong {
  display: block;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 18px;
  color: var(--primary-deep);
}

.counts span {
  font-size: 11px;
  color: var(--muted);
}

.title {
  font-size: 32px;
  line-height: 1.35;
}

.author {
  color: var(--muted);
  margin: 6px 0 12px;
}

.rate-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.score {
  font-size: 22px;
  color: var(--accent);
  font-family: 'Noto Serif SC', 'Songti SC', serif;
}

.tags {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.tag {
  background: var(--primary-soft);
  color: var(--primary-deep);
  border-radius: 6px;
  padding: 3px 10px;
  font-size: 12px;
}

.intro {
  color: #464132;
  line-height: 2;
  margin: 0 0 22px;
  white-space: pre-wrap;
}

.mark-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.note {
  margin: 10px 0 0;
}

.review-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 8px;
}

.review-input {
  margin-top: 4px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

.list-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.list-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: transform 0.18s ease;
}

.list-card:hover {
  transform: translateY(-3px);
}

.list-card p {
  margin: 0;
  min-height: 42px;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 820px) {
  .detail {
    grid-template-columns: 1fr;
    padding: 20px;
  }
  .cover-col {
    flex-direction: row;
    justify-content: flex-start;
    align-items: flex-start;
  }
  .counts {
    grid-template-columns: repeat(2, 1fr);
  }
  .title {
    font-size: 24px;
  }
}
</style>
