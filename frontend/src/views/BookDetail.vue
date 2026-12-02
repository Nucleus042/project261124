<template>
  <div v-if="book" class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/books' }">书库</el-breadcrumb-item>
      <el-breadcrumb-item>{{ book.title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <!-- 顶部书籍档案卡 -->
    <section class="detail card" :style="dossierStyle">
      <div class="cover-col">
        <BookCover :book="book" width="196px" radius="12px" />
        <div class="counts">
          <div class="count-cell">
            <strong>{{ book.wantCount }}</strong>
            <span>想读</span>
          </div>
          <div class="count-cell">
            <strong>{{ book.readingCount }}</strong>
            <span>在读</span>
          </div>
          <div class="count-cell">
            <strong>{{ book.readCount }}</strong>
            <span>读过</span>
          </div>
          <div class="count-cell">
            <strong>{{ book.listCount }}</strong>
            <span>书单</span>
          </div>
        </div>
      </div>

      <div class="info-col">
        <div class="flex-between wrap head-top">
          <div>
            <div class="tags">
              <router-link
                v-if="book.categoryName"
                class="tag"
                :to="{ path: '/books', query: { categoryId: book.categoryId } }"
              >
                {{ book.categoryName }}
              </router-link>
              <span v-if="book.createTime" class="muted tiny">收录于 {{ formatDate(book.createTime) }}</span>
            </div>
            <h1 class="title">{{ book.title }}</h1>
            <p class="author">{{ book.author }} · 著</p>
          </div>
          <el-tag v-if="book.status === 0" type="info" effect="plain">已下架</el-tag>
        </div>

        <div class="score-banner">
          <div class="score-num">
            <strong>{{ Number(book.avgScore || 0).toFixed(1) }}</strong>
            <span>/ 5.0</span>
          </div>
          <div class="score-meta">
            <el-rate :model-value="Number(book.avgScore || 0)" disabled allow-half />
            <div class="muted tiny">{{ book.reviewCount }} 人评分 · {{ book.markCount }} 人标记阅读状态</div>
          </div>
        </div>

        <div class="intro-block">
          <span class="intro-label">内容简介</span>
          <p class="intro">{{ book.intro || '暂无简介' }}</p>
        </div>

        <div class="action-bar">
          <div class="mark-pills" role="group" aria-label="阅读状态标记">
            <button
              v-for="s in [1, 2, 3]"
              :key="s"
              type="button"
              class="mark-pill"
              :class="{ active: book.myMark === s }"
              @click="toggleMark(s)"
            >
              <el-icon>
                <Clock v-if="s === 1" />
                <Reading v-else-if="s === 2" />
                <CircleCheck v-else />
              </el-icon>
              <span>{{ markText[s] }}</span>
            </button>
          </div>

          <el-button round plain :disabled="!store.isLogin" @click="openListDialog">
            <el-icon><Collection /></el-icon>
            <span>加入书单</span>
          </el-button>

          <el-button
            v-if="isSafeHttpUrl(book.sourceUrl)"
            round
            text
            tag="a"
            :href="book.sourceUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            <span>来源链接</span>
            <el-icon><TopRight /></el-icon>
          </el-button>
        </div>

        <p class="muted tiny note">
          平台仅收录书籍元数据，来源链接用于跳转到外部站点查看详情，不存储、不传播正文。
        </p>
      </div>
    </section>

    <!-- 双栏内容区：书评主栏 + 书单侧栏 -->
    <div class="detail-grid">
      <section id="reviews" ref="reviewSectionRef" class="review-section">
        <div class="section-head">
          <div>
            <span class="section-kicker">BOOK REVIEWS</span>
            <h2 class="section-title">书友评书</h2>
            <p class="section-sub">写下你的阅读感受，优质长评有机会被加精展示</p>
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
                <el-avatar :size="36" :src="store.userInfo?.avatar || undefined" class="form-avatar">
                  {{ firstChar(store.displayName) }}
                </el-avatar>
                <div>
                  <strong>{{ store.displayName }}</strong>
                  <div class="muted tiny">写下新的阅读感受，同一本书可多次发表书评</div>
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
            <div class="flex-between wrap">
              <span class="muted tiny">内容需 5-5000 字，支持发表多条书评，每本书首次发评可获积分</span>
              <el-button
                v-if="store.isLogin"
                type="primary"
                round
                :loading="submitting"
                @click="submitReview"
              >
                发表书评
              </el-button>
              <el-button v-else type="primary" round @click="router.push('/login')">去登录写评</el-button>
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

      <aside class="detail-aside">
        <div class="card pad side-box">
          <div class="flex-between side-head">
            <h3>收录该书的书单</h3>
            <router-link to="/booklists" class="muted tiny">书单广场 →</router-link>
          </div>
          <div v-if="lists.length" class="side-lists">
            <router-link v-for="list in lists" :key="list.id" :to="`/booklists/${list.id}`" class="side-list-item">
              <div class="flex-between">
                <strong class="line-clamp-1">{{ list.title }}</strong>
                <span class="side-count">{{ list.itemCount }} 本</span>
              </div>
              <p class="muted tiny line-clamp-2">{{ list.description || '书友主题精选书单' }}</p>
              <span class="muted tiny">by {{ list.nickname }}</span>
            </router-link>
          </div>
          <div v-else class="muted small empty-side">
            暂无公开书单收录此书，你可以点击「加入书单」将它收入囊中。
          </div>
        </div>

        <div class="card pad side-box covenant">
          <h4>书语阅读公约</h4>
          <p class="muted tiny">
            鼓励基于作品本身的真诚探讨与有理有据的批评；请在剧透前适度留白，尊重每位读者的阅读体验。
          </p>
        </div>
      </aside>
    </div>

    <el-dialog v-model="listDialog" title="加入书单" width="460px">
      <el-form label-position="top">
        <template v-if="!quickCreateMode && myLists.length">
          <el-form-item label="选择书单">
            <div class="flex" style="width: 100%">
              <el-select v-model="selectedListId" placeholder="请选择我的书单" style="flex: 1">
                <el-option v-for="list in myLists" :key="list.id" :label="list.title" :value="list.id" />
              </el-select>
              <el-button round plain @click="quickCreateMode = true">+ 新建书单</el-button>
            </div>
          </el-form-item>
        </template>

        <template v-else>
          <el-alert
            v-if="!myLists.length"
            type="info"
            :closable="false"
            title="你还没有书单，可在此快捷创建并直接收录本书"
            style="margin-bottom: 14px"
          />
          <div v-else class="flex-between" style="margin-bottom: 10px">
            <span class="small"><strong>快捷创建新书单</strong></span>
            <el-button text size="small" @click="quickCreateMode = false">返回选择已有书单</el-button>
          </div>
          <el-form-item label="书单名称" required>
            <el-input v-model="quickListForm.title" maxlength="100" show-word-limit placeholder="例如：近期私藏书单" />
          </el-form-item>
          <el-form-item label="书单简介（选填）">
            <el-input
              v-model="quickListForm.description"
              type="textarea"
              :rows="2"
              maxlength="500"
              placeholder="简要说明书单主题"
            />
          </el-form-item>
          <el-form-item label="可见性">
            <el-switch v-model="quickListForm.publicList" active-text="公开" inactive-text="私密" />
          </el-form-item>
        </template>

        <el-form-item label="推荐语（选填）">
          <el-input v-model="listNote" maxlength="255" placeholder="为什么把这本书放进书单？" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="listDialog = false">取消</el-button>
        <el-button
          v-if="quickCreateMode || !myLists.length"
          round
          type="primary"
          :loading="listSubmitting"
          @click="createAndAddToList"
        >
          创建并加入
        </el-button>
        <el-button
          v-else
          round
          type="primary"
          :disabled="!selectedListId"
          :loading="listSubmitting"
          @click="addToList"
        >
          加入
        </el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else-if="loading" class="page loading">
    <el-skeleton :rows="8" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import ReviewItem from '@/components/ReviewItem.vue'
import { getBook } from '@/api/book'
import { getReviews, saveReview } from '@/api/review'
import { createBookList, getBookLists, getMyBookLists, addBookToBookList } from '@/api/booklist'
import { removeMark, setMark } from '@/api/mark'
import { useUserStore } from '@/stores/user'
import { coverAccent, firstChar, formatDate, isSafeHttpUrl, markText } from '@/utils/format'
import type { BookDetail, BookList, Review } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const book = ref<BookDetail | null>(null)
const loading = ref(true)
const reviews = ref<Review[]>([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewSize = 5
const reviewSort = ref('time')
const reviewLoading = ref(false)
const submitting = ref(false)
const reviewForm = reactive({ score: 5, content: '' })
const reviewSectionRef = ref<HTMLElement | null>(null)

const lists = ref<BookList[]>([])
const listDialog = ref(false)
const myLists = ref<BookList[]>([])
const selectedListId = ref<number | undefined>(undefined)
const listNote = ref('')
const quickCreateMode = ref(false)
const listSubmitting = ref(false)
const quickListForm = reactive({ title: '', description: '', publicList: true })

const bookId = computed(() => Number(route.params.id))

const dossierStyle = computed(() => {
  if (!book.value) return {}
  const accent = coverAccent(book.value.title)
  return {
    background: `radial-gradient(circle at 8% 15%, ${accent}14, transparent 42%), var(--card)`
  }
})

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

async function reloadReviews() {
  reviewPage.value = 1
  await Promise.all([loadReviews(), loadBook()])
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
    await saveReview({ bookId: bookId.value, score: reviewForm.score, content: reviewForm.content.trim() })
    ElMessage.success('书评发表成功')
    reviewForm.score = 5
    reviewForm.content = ''
    reviewPage.value = 1
    await Promise.all([loadReviews(), loadBook()])
  } finally {
    submitting.value = false
  }
}

async function onReviewDeleted() {
  await Promise.all([loadReviews(), loadBook()])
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
  quickCreateMode.value = data.records.length === 0
  quickListForm.title = ''
  quickListForm.description = ''
  quickListForm.publicList = true
  listDialog.value = true
}

async function addToList() {
  if (!selectedListId.value) return
  listSubmitting.value = true
  try {
    await addBookToBookList(selectedListId.value, { bookId: bookId.value, note: listNote.value || undefined })
    ElMessage.success('已加入书单')
    listDialog.value = false
    await Promise.all([loadLists(), loadBook()])
  } finally {
    listSubmitting.value = false
  }
}

async function createAndAddToList() {
  const title = quickListForm.title.trim()
  if (!title) {
    ElMessage.warning('请输入书单名称')
    return
  }
  listSubmitting.value = true
  try {
    const newListId = await createBookList({
      title,
      description: quickListForm.description.trim() || undefined,
      isPublic: quickListForm.publicList ? 1 : 0
    })
    await addBookToBookList(newListId, { bookId: bookId.value, note: listNote.value || undefined })
    ElMessage.success('已创建书单并加入')
    listDialog.value = false
    await Promise.all([loadLists(), loadBook()])
  } finally {
    listSubmitting.value = false
  }
}

async function loadLists() {
  const data = await getBookLists({ bookId: bookId.value, current: 1, size: 6 })
  lists.value = data.records
}

async function loadAll() {
  await loadBook()
  await Promise.all([loadReviews(), loadLists()])
  if (route.hash === '#reviews') {
    await nextTick()
    reviewSectionRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

watch(
  () => route.params.id,
  (val) => {
    if (route.name === 'book-detail' && val) {
      reviewPage.value = 1
      loadAll()
    }
  }
)

onMounted(loadAll)
</script>

<style scoped>
.crumb {
  margin-bottom: 18px;
}

.detail {
  display: grid;
  grid-template-columns: 224px minmax(0, 1fr);
  gap: 34px;
  padding: 32px;
  margin-bottom: 36px;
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
  background: var(--paper-soft);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 10px 6px;
  text-align: center;
}

.count-cell strong {
  display: block;
  font-family: var(--font-serif);
  font-size: 17px;
  color: var(--primary-deep);
  line-height: 1.25;
}

.count-cell span {
  font-size: 11px;
  color: var(--muted);
}

.tags {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.tag {
  background: var(--primary-soft);
  color: var(--primary-deep);
  border: 1px solid rgba(36, 92, 79, 0.2);
  border-radius: 999px;
  padding: 2px 12px;
  font-size: 12px;
  font-weight: 500;
}

.title {
  font-size: 34px;
  line-height: 1.3;
}

.author {
  color: var(--muted);
  font-size: 14.5px;
  margin: 6px 0 16px;
}

.score-banner {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  margin-bottom: 18px;
  width: fit-content;
  flex-wrap: wrap;
}

.score-num {
  display: flex;
  align-items: baseline;
  gap: 3px;
  padding-right: 14px;
  border-right: 1px solid var(--line);
}

.score-num strong {
  font-family: var(--font-serif);
  font-size: 28px;
  line-height: 1;
  color: var(--accent);
}

.score-num span {
  font-size: 12px;
  color: var(--muted);
}

.intro-block {
  margin-bottom: 22px;
}

.intro-label {
  display: inline-block;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--muted);
  margin-bottom: 6px;
}

.intro {
  color: var(--ink-soft);
  line-height: 1.95;
  margin: 0;
  white-space: pre-wrap;
  font-size: 14.5px;
}

.action-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.mark-pills {
  display: inline-flex;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 3px;
  gap: 3px;
}

.mark-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  color: var(--ink-soft);
  font-family: inherit;
  font-size: 13px;
  padding: 6px 14px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.mark-pill:hover {
  color: var(--primary-deep);
  background: rgba(36, 92, 79, 0.06);
}

.mark-pill.active {
  background: var(--primary);
  color: #fff;
  font-weight: 500;
  box-shadow: 0 2px 8px rgba(36, 92, 79, 0.24);
}

.note {
  margin: 12px 0 0;
}

/* 下方双栏 */
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 310px;
  gap: 24px;
  align-items: start;
}

.review-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 18px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.form-avatar {
  background: var(--primary);
  color: #fff;
}

.review-input {
  margin-top: 2px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

.detail-aside {
  display: flex;
  flex-direction: column;
  gap: 16px;
  position: sticky;
  top: 88px;
}

.side-head {
  margin-bottom: 12px;
}

.side-head h3 {
  font-size: 16px;
}

.side-lists {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.side-list-item {
  display: block;
  padding: 11px 12px;
  border-radius: 10px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  transition: border-color 0.18s ease, transform 0.18s ease;
}

.side-list-item:hover {
  border-color: var(--primary);
  transform: translateY(-2px);
}

.side-list-item strong {
  font-family: var(--font-serif);
  font-size: 14px;
}

.side-count {
  font-size: 11px;
  color: var(--primary-deep);
  background: var(--primary-soft);
  padding: 1px 7px;
  border-radius: 999px;
  flex-shrink: 0;
}

.side-list-item p {
  margin: 4px 0 6px;
}

.empty-side {
  line-height: 1.75;
}

.covenant {
  background: linear-gradient(150deg, var(--card), var(--primary-soft));
}

.covenant h4 {
  font-size: 15px;
  margin-bottom: 6px;
}

.covenant p {
  margin: 0;
  line-height: 1.75;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 960px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .detail-aside {
    position: static;
  }
}

@media (max-width: 820px) {
  .detail {
    grid-template-columns: 1fr;
    padding: 20px;
    gap: 22px;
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
    font-size: 25px;
  }
}
</style>
