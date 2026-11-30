<template>
  <div class="page">
    <section class="hero">
      <div class="hero-main">
        <el-carousel v-if="carousel.length" height="308px" :interval="5200" arrow="hover" indicator-position="none">
          <el-carousel-item v-for="item in carousel" :key="item.id">
            <div class="slide" :style="slideStyle(item)">
              <div class="slide-inner">
                <span class="kicker">书语 · 发现好书</span>
                <h2>{{ item.title }}</h2>
                <p>{{ excerpt(item.content, 96) }}</p>
                <div class="flex">
                  <el-button round @click="router.push('/books')">进入书库</el-button>
                  <el-button round text class="ghost" @click="router.push('/recommend')">推荐一本书</el-button>
                </div>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
        <div v-else class="slide" :style="{ background: coverGradient('书语') }">
          <div class="slide-inner">
            <span class="kicker">书语 · 发现好书</span>
            <h2>找一本好书，遇见同好</h2>
            <p>不收录正文，只聊书、评书、荐书。</p>
          </div>
        </div>
      </div>

      <aside class="hero-side card pad">
        <div class="flex-between">
          <h3 class="side-title">公告</h3>
          <el-tag size="small" effect="plain">共 {{ announcements.length }} 条</el-tag>
        </div>
        <ul v-if="announcements.length" class="notice-list">
          <li v-for="item in announcements" :key="item.id">
            <span class="dot"></span>
            <div>
              <strong>{{ item.title }}</strong>
              <p class="muted small line-clamp-2">{{ item.content }}</p>
            </div>
          </li>
        </ul>
        <el-empty v-else :image-size="60" description="暂无公告" />

        <div class="side-foot">
          <div class="stat">
            <strong>{{ stats.books }}</strong>
            <span>在架书籍</span>
          </div>
          <div class="stat">
            <strong>{{ stats.reviews }}</strong>
            <span>书评</span>
          </div>
          <div class="stat">
            <strong>{{ stats.posts }}</strong>
            <span>帖子</span>
          </div>
        </div>
      </aside>
    </section>

    <section class="section categories">
      <div class="section-head">
        <h2 class="section-title">按分类找书</h2>
        <router-link to="/books" class="muted small">查看全部 →</router-link>
      </div>
      <div class="cat-row">
        <button
          v-for="cat in categories"
          :key="cat.id"
          class="cat-chip"
          @click="router.push({ path: '/books', query: { categoryId: cat.id } })"
        >
          {{ cat.name }}
        </button>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <h2 class="section-title">热门榜单</h2>
          <p class="section-sub">按评分与标记人数综合排序</p>
        </div>
        <router-link to="/books" class="muted small">更多好书 →</router-link>
      </div>
      <div v-if="hotBooks.length" class="book-grid">
        <BookCard v-for="book in hotBooks" :key="book.id" :book="book" />
      </div>
      <el-empty v-else description="书库正在建设中" />
    </section>

    <section class="section new-area">
      <div class="section-head">
        <div>
          <h2 class="section-title">新书上架</h2>
          <p class="section-sub">书友推荐、管理员审核通过的新书</p>
        </div>
        <router-link to="/recommend" class="muted small">我也要推荐 →</router-link>
      </div>
      <div v-if="newBooks.length" class="book-grid">
        <BookCard v-for="book in newBooks" :key="book.id" :book="book" />
      </div>
    </section>

    <section class="join card pad">
      <div>
        <h3>把你读过的好书，留在书语</h3>
        <p class="muted small">
          标记想读 / 在读 / 读过，写下书评，整理书单，或者到论坛和书友聊聊。
        </p>
      </div>
      <div class="flex">
        <el-button round type="primary" @click="router.push(store.isLogin ? '/marks' : '/register')">
          {{ store.isLogin ? '管理我的标记' : '注册成为书友' }}
        </el-button>
        <el-button round @click="router.push('/forum')">去论坛看看</el-button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import BookCard from '@/components/BookCard.vue'
import { getBooks, getCategories, getHotBooks } from '@/api/book'
import { getNotices } from '@/api/notice'
import { getStatsSummary } from '@/api/stats'
import { useUserStore } from '@/stores/user'
import { coverGradient, excerpt } from '@/utils/format'
import type { Book, Category, Notice } from '@/types'

const router = useRouter()
const store = useUserStore()

const carousel = ref<Notice[]>([])
const announcements = ref<Notice[]>([])
const categories = ref<Category[]>([])
const hotBooks = ref<Book[]>([])
const newBooks = ref<Book[]>([])
const stats = reactive({ books: 0, reviews: 0, posts: 0 })

function slideStyle(item: Notice) {
  if (item.image) {
    return {
      backgroundImage: `linear-gradient(95deg, rgba(22, 42, 36, 0.84) 0%, rgba(22, 42, 36, 0.42) 65%, rgba(22, 42, 36, 0.25) 100%), url("${item.image}")`,
      backgroundSize: 'cover',
      backgroundPosition: 'center'
    }
  }
  return { background: coverGradient(item.title) }
}

onMounted(async () => {
  const [carouselData, noticeData, categoryData, hot, latest, summary] = await Promise.all([
    getNotices(2),
    getNotices(1),
    getCategories(),
    getHotBooks(8),
    getBooks({ current: 1, size: 8, sortBy: 'new' }),
    getStatsSummary()
  ])
  carousel.value = carouselData
  announcements.value = noticeData
  categories.value = categoryData
  hotBooks.value = hot
  newBooks.value = latest.records
  stats.books = summary.books
  stats.reviews = summary.reviews
  stats.posts = summary.posts
})
</script>

<style scoped>
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1.9fr) minmax(280px, 1fr);
  gap: 20px;
  margin-bottom: 34px;
}

.hero-main {
  border-radius: 18px;
  overflow: hidden;
  box-shadow: var(--shadow-md);
}

.slide {
  height: 100%;
  color: #fdfaf2;
  display: flex;
  align-items: center;
  padding: 34px 40px;
  position: relative;
}

.slide::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 85% 20%, rgba(255, 255, 255, 0.24), transparent 55%);
  pointer-events: none;
}

.slide-inner {
  max-width: 460px;
  position: relative;
  z-index: 1;
}

.kicker {
  font-size: 12px;
  letter-spacing: 0.24em;
  opacity: 0.78;
}

.slide h2 {
  color: #fff;
  font-size: 30px;
  margin: 10px 0 12px;
  line-height: 1.35;
}

.slide p {
  margin: 0 0 20px;
  font-size: 14px;
  opacity: 0.88;
  line-height: 1.8;
}

.slide .ghost {
  color: #fff;
}

.hero-side {
  display: flex;
  flex-direction: column;
}

.side-title {
  font-size: 17px;
}

.notice-list {
  list-style: none;
  margin: 10px 0 0;
  padding: 0;
  flex: 1;
}

.notice-list li {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
}

.notice-list li:last-child {
  border-bottom: none;
}

.notice-list strong {
  font-size: 13px;
}

.notice-list p {
  margin: 2px 0 0;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent);
  margin-top: 9px;
  flex-shrink: 0;
}

.side-foot {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
  margin-top: 12px;
}

.stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}

.stat strong {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 22px;
  color: var(--primary-deep);
}

.stat span {
  font-size: 11px;
  color: var(--muted);
}

.cat-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.cat-chip {
  border: 1px solid var(--line);
  background: var(--card);
  border-radius: 999px;
  padding: 8px 20px;
  font-size: 14px;
  color: #4d4638;
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: inherit;
}

.cat-chip:hover {
  border-color: var(--primary);
  color: var(--primary-deep);
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.new-area {
  padding-top: 4px;
}

.join {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: linear-gradient(120deg, #fffdf9, #eef4f0);
  border-style: solid;
}

.join h3 {
  font-size: 20px;
  margin-bottom: 4px;
}

.join p {
  margin: 0;
}

@media (max-width: 900px) {
  .hero {
    grid-template-columns: 1fr;
  }
  .slide {
    padding: 24px;
  }
  .slide h2 {
    font-size: 22px;
  }
  .join {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
