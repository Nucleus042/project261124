<template>
  <div class="page">
    <!-- 杂志风首屏 Hero -->
    <section class="hero">
      <div class="hero-main">
        <el-carousel v-if="carousel.length" height="336px" :interval="5600" arrow="hover">
          <el-carousel-item v-for="item in carousel" :key="item.id">
            <div class="slide" :style="slideStyle(item)">
              <svg class="slide-ornament" viewBox="0 0 240 240" aria-hidden="true">
                <circle cx="150" cy="95" r="76" fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="1" />
                <circle cx="150" cy="95" r="52" fill="none" stroke="rgba(216,182,121,0.22)" stroke-width="1" stroke-dasharray="4 4" />
                <path d="M90 155 Q150 120 210 155" fill="none" stroke="rgba(255,255,255,0.14)" stroke-width="1.2" />
              </svg>
              <div class="slide-inner">
                <span class="kicker">BOOKTALK · 本期荐读</span>
                <h2>{{ item.title }}</h2>
                <p>{{ excerpt(item.content, 92) }}</p>
                <div class="flex wrap hero-cta">
                  <el-button class="cta-primary" round @click="router.push('/books')">
                    <span>进入书库</span>
                    <el-icon><ArrowRight /></el-icon>
                  </el-button>
                  <el-button class="cta-ghost" round @click="router.push('/recommend')">
                    推荐一本书
                  </el-button>
                </div>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
        <div v-else class="slide fallback-slide" :style="{ background: coverGradient('书语') }">
          <svg class="slide-ornament" viewBox="0 0 240 240" aria-hidden="true">
            <circle cx="150" cy="95" r="76" fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="1" />
            <circle cx="150" cy="95" r="52" fill="none" stroke="rgba(216,182,121,0.22)" stroke-width="1" stroke-dasharray="4 4" />
          </svg>
          <div class="slide-inner">
            <span class="kicker">BOOKTALK · 书语沙龙</span>
            <h2>找一本好书，遇见同好</h2>
            <p>不收录正文，只聊书、评书、荐书。让每一次阅读都有回响。</p>
            <div class="flex wrap hero-cta">
              <el-button class="cta-primary" round @click="router.push('/books')">进入书库</el-button>
              <el-button class="cta-ghost" round @click="router.push('/recommend')">推荐一本书</el-button>
            </div>
          </div>
        </div>
      </div>

      <aside class="hero-side card pad">
        <div class="flex-between side-head">
          <div>
            <span class="side-kicker">BULLETIN</span>
            <h3 class="side-title">编者按 · 公告</h3>
          </div>
          <span class="notice-count">{{ announcements.length }} 则</span>
        </div>

        <ul v-if="announcements.length" class="notice-list">
          <li
            v-for="item in announcements"
            :key="item.id"
            class="notice-item"
            @click="openNotice(item)"
          >
            <span class="dot"></span>
            <div class="grow">
              <strong>{{ item.title }}</strong>
              <p class="muted small line-clamp-2">{{ item.content }}</p>
            </div>
          </li>
        </ul>
        <el-empty v-else :image-size="56" description="暂无公告" />

        <div class="side-foot">
          <div class="stat">
            <strong>{{ stats.books }}</strong>
            <span>在架书籍</span>
          </div>
          <div class="stat">
            <strong>{{ stats.reviews }}</strong>
            <span>书友书评</span>
          </div>
          <div class="stat">
            <strong>{{ stats.posts }}</strong>
            <span>沙龙帖子</span>
          </div>
        </div>
      </aside>
    </section>

    <!-- 分类速览 -->
    <section class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">CLASSIFICATION</span>
          <h2 class="section-title">按分类找书</h2>
        </div>
        <router-link to="/books" class="more-link">
          <span>浏览全库</span>
          <el-icon><ArrowRight /></el-icon>
        </router-link>
      </div>
      <div class="cat-tree-grid" v-if="categories.length">
        <div v-for="(cat, idx) in categories" :key="cat.id" class="cat-group card">
          <button
            type="button"
            class="cat-chip-head"
            @click="router.push({ path: '/books', query: { categoryId: cat.id } })"
          >
            <span class="cat-index">{{ String(idx + 1).padStart(2, '0') }}</span>
            <strong>{{ cat.name }}</strong>
            <span class="cat-num muted tiny">{{ cat.bookCount }} 本</span>
          </button>
          <div v-if="cat.children && cat.children.length" class="cat-children">
            <button
              v-for="sub in cat.children"
              :key="sub.id"
              type="button"
              class="sub-chip"
              @click="router.push({ path: '/books', query: { categoryId: sub.id } })"
            >
              {{ sub.name }}
            </button>
          </div>
        </div>
      </div>
      <div v-else class="card pad empty-cat muted small">暂无分类标签</div>
    </section>

    <!-- 热门口碑榜 -->
    <section class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">TOP RATED</span>
          <h2 class="section-title">热门口碑榜</h2>
          <p class="section-sub">按书友评分与标记热度综合排序</p>
        </div>
        <router-link to="/books?sortBy=hot" class="more-link">
          <span>更多好书</span>
          <el-icon><ArrowRight /></el-icon>
        </router-link>
      </div>
      <div v-if="hotBooks.length" class="book-grid">
        <BookCard v-for="(book, idx) in hotBooks" :key="book.id" :book="book" :rank="idx + 1" />
      </div>
      <el-empty v-else description="书库正在建设中" />
    </section>

    <!-- 精选书单与论坛热议 -->
    <section v-if="featuredLists.length || hotPosts.length" class="section community-grid">
      <div v-if="featuredLists.length" class="community-col">
        <div class="section-head">
          <div>
            <span class="section-kicker">ANTHOLOGIES</span>
            <h2 class="section-title">热门书单</h2>
          </div>
          <router-link to="/booklists" class="more-link">
            <span>书单广场</span>
            <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <div class="mini-lists">
          <router-link
            v-for="list in featuredLists"
            :key="list.id"
            :to="`/booklists/${list.id}`"
            class="mini-list-card card"
          >
            <span class="spine-bar" :style="{ background: coverAccent(list.title) }"></span>
            <div class="mini-list-body">
              <div class="flex-between">
                <strong class="mini-list-title line-clamp-1">{{ list.title }}</strong>
                <span class="count-pill">{{ list.itemCount }} 本</span>
              </div>
              <p class="muted small line-clamp-2">{{ list.description || '书友精心整理的主题阅读书单' }}</p>
              <div class="flex-between tiny muted mini-list-foot">
                <span>by {{ list.nickname }}</span>
                <span>{{ list.subscribeCount }} 人订阅</span>
              </div>
            </div>
          </router-link>
        </div>
      </div>

      <div v-if="hotPosts.length" class="community-col">
        <div class="section-head">
          <div>
            <span class="section-kicker">SALON DISCUSSIONS</span>
            <h2 class="section-title">论坛热议</h2>
          </div>
          <router-link to="/forum" class="more-link">
            <span>进入论坛</span>
            <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <div class="mini-posts card">
          <router-link
            v-for="post in hotPosts"
            :key="post.id"
            :to="`/posts/${post.id}`"
            class="mini-post-row"
          >
            <div class="grow">
              <div class="flex wrap mini-post-head">
                <span v-if="post.top === 1" class="tag-seal">置顶</span>
                <span v-else-if="post.featured === 1" class="tag-gold">加精</span>
                <span class="tag-board">{{ post.boardName }}</span>
                <strong class="mini-post-title line-clamp-1">{{ post.title }}</strong>
              </div>
              <div class="muted tiny mini-post-meta">
                <span>{{ post.nickname }}</span>
                <span>·</span>
                <span>{{ post.replyCount }} 回复</span>
                <span>·</span>
                <span>{{ post.viewCount }} 浏览</span>
              </div>
            </div>
            <el-icon class="row-arrow"><ArrowRight /></el-icon>
          </router-link>
        </div>
      </div>
    </section>

    <!-- 新书上架 -->
    <section class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">NEW ARRIVALS</span>
          <h2 class="section-title">新书上架</h2>
          <p class="section-sub">书友推荐、管理员审核通过的新入库好书</p>
        </div>
        <router-link to="/recommend" class="more-link">
          <span>我也要推荐</span>
          <el-icon><ArrowRight /></el-icon>
        </router-link>
      </div>
      <div v-if="newBooks.length" class="book-grid">
        <BookCard v-for="book in newBooks" :key="book.id" :book="book" />
      </div>
      <el-empty v-else :image-size="64" description="暂无新书上架" />
    </section>

    <!-- 底部沙龙邀请横幅 -->
    <section class="join">
      <div class="join-inner">
        <span class="join-kicker">READ · REVIEW · CURATE</span>
        <h3>把你读过的好书，留在书语</h3>
        <p>
          标记想读、在读与读过，写下一篇诚实的书评，整理属于你的主题书单，或在论坛遇见口味相投的人。
        </p>
      </div>
      <div class="flex wrap join-actions">
        <el-button class="join-primary" round @click="router.push(store.isLogin ? '/marks' : '/register')">
          {{ store.isLogin ? '管理我的标记' : '注册成为书友' }}
        </el-button>
        <el-button class="join-ghost" round @click="router.push('/forum')">去论坛聊聊</el-button>
      </div>
    </section>

    <!-- 公告详情弹窗 -->
    <el-dialog v-model="noticeVisible" :title="activeNotice?.title || '公告详情'" width="480px">
      <p class="notice-detail">{{ activeNotice?.content || '暂无详细内容' }}</p>
      <template #footer>
        <el-button type="primary" round @click="noticeVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import BookCard from '@/components/BookCard.vue'
import { getBooks, getCategoryTree, getHotBooks } from '@/api/book'
import { getBookLists } from '@/api/booklist'
import { getPosts } from '@/api/forum'
import { getNotices } from '@/api/notice'
import { getStatsSummary } from '@/api/stats'
import { useUserStore } from '@/stores/user'
import { coverAccent, coverGradient, excerpt } from '@/utils/format'
import type { Book, BookList, CategoryTree, Notice, Post } from '@/types'

const router = useRouter()
const store = useUserStore()

const carousel = ref<Notice[]>([])
const announcements = ref<Notice[]>([])
const categories = ref<CategoryTree[]>([])
const hotBooks = ref<Book[]>([])
const newBooks = ref<Book[]>([])
const featuredLists = ref<BookList[]>([])
const hotPosts = ref<Post[]>([])
const stats = reactive({ books: 0, reviews: 0, posts: 0 })

const noticeVisible = ref(false)
const activeNotice = ref<Notice | null>(null)

function openNotice(item: Notice) {
  activeNotice.value = item
  noticeVisible.value = true
}

function slideStyle(item: Notice) {
  if (item.image) {
    return {
      backgroundImage: `linear-gradient(100deg, rgba(18, 43, 36, 0.9) 0%, rgba(18, 43, 36, 0.56) 62%, rgba(18, 43, 36, 0.3) 100%), url("${item.image}")`,
      backgroundSize: 'cover',
      backgroundPosition: 'center'
    }
  }
  return { background: coverGradient(item.title) }
}

onMounted(async () => {
  const [carouselData, noticeData, categoryData, hot, latest, summary, listPage, postPage] = await Promise.all([
    getNotices(2),
    getNotices(1),
    getCategoryTree(),
    getHotBooks(8),
    getBooks({ current: 1, size: 8, sortBy: 'new' }),
    getStatsSummary(),
    getBookLists({ sortBy: 'hot', current: 1, size: 3 }).catch(() => null),
    getPosts({ sortBy: 'hot', current: 1, size: 4 }).catch(() => null)
  ])
  carousel.value = carouselData
  announcements.value = noticeData
  categories.value = categoryData
  hotBooks.value = hot
  newBooks.value = latest.records
  stats.books = summary.books
  stats.reviews = summary.reviews
  stats.posts = summary.posts
  if (listPage) featuredLists.value = listPage.records
  if (postPage) hotPosts.value = postPage.records
})
</script>

<style scoped>
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1.85fr) minmax(300px, 1fr);
  gap: 22px;
  margin-bottom: 42px;
}

.hero-main {
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-md);
  border: 1px solid rgba(255, 255, 255, 0.2);
  display: flex;
  flex-direction: column;
}

.hero-main :deep(.el-carousel) {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.hero-main :deep(.el-carousel__container) {
  flex: 1;
  height: auto !important;
  min-height: 336px;
}

.hero-main :deep(.el-carousel__indicators--horizontal) {
  bottom: 14px;
}

.hero-main :deep(.el-carousel__button) {
  width: 22px;
  height: 4px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.55);
}

.hero-main :deep(.el-carousel__indicator.is-active .el-carousel__button) {
  width: 34px;
  background: #f5dfb2;
}

.slide {
  height: 100%;
  min-height: 336px;
  flex: 1;
  color: #fdfaf2;
  display: flex;
  align-items: center;
  padding: 36px 44px;
  position: relative;
  overflow: hidden;
}

.slide::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at 86% 18%, rgba(255, 245, 220, 0.16), transparent 52%);
  pointer-events: none;
}

.slide-ornament {
  position: absolute;
  right: 14px;
  top: 50%;
  transform: translateY(-50%);
  width: 240px;
  height: 240px;
  pointer-events: none;
}

.slide-inner {
  max-width: 500px;
  position: relative;
  z-index: 1;
}

.kicker {
  display: inline-block;
  font-size: 11px;
  letter-spacing: 0.24em;
  color: #ebd6a9;
  font-weight: 600;
}

.slide h2 {
  color: #fff;
  font-size: 31px;
  margin: 10px 0 12px;
  line-height: 1.32;
}

.slide p {
  margin: 0 0 24px;
  font-size: 14.5px;
  color: rgba(252, 248, 239, 0.88);
  line-height: 1.85;
}

.hero-cta {
  gap: 10px;
}

.cta-primary {
  background: #faf3e4;
  border-color: #faf3e4;
  color: var(--primary-deep);
  font-weight: 600;
  padding: 10px 22px;
}

.cta-primary:hover {
  background: #fff;
  border-color: #fff;
  color: var(--primary-deep);
}

.cta-ghost {
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(255, 255, 255, 0.34);
  color: #fff;
  backdrop-filter: blur(6px);
}

.cta-ghost:hover {
  background: rgba(255, 255, 255, 0.22);
  border-color: rgba(255, 255, 255, 0.55);
  color: #fff;
}

/* 公告侧卡 */
.hero-side {
  display: flex;
  flex-direction: column;
  padding: 20px 22px;
}

.side-head {
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line);
}

.side-kicker {
  display: block;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: var(--accent);
}

.side-title {
  font-size: 17px;
  margin-top: 1px;
}

.notice-count {
  font-size: 11.5px;
  color: var(--muted);
  background: var(--paper-soft);
  border: 1px solid var(--line);
  padding: 2px 9px;
  border-radius: 999px;
}

.notice-list {
  list-style: none;
  margin: 6px 0 0;
  padding: 0;
  flex: 1;
}

.notice-item {
  display: flex;
  gap: 10px;
  padding: 11px 8px;
  margin: 0 -8px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
  cursor: pointer;
  transition: background 0.16s ease;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-item:hover {
  background: var(--paper-soft);
}

.notice-item strong {
  font-size: 13.5px;
  color: var(--ink);
  transition: color 0.16s ease;
}

.notice-item:hover strong {
  color: var(--primary);
}

.notice-item p {
  margin: 3px 0 0;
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
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  padding-top: 14px;
  border-top: 1px solid var(--line);
  margin-top: 10px;
}

.stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
}

.stat + .stat::before {
  content: '';
  position: absolute;
  left: 0;
  top: 6px;
  bottom: 6px;
  width: 1px;
  background: var(--line);
}

.stat strong {
  font-family: var(--font-serif);
  font-size: 23px;
  color: var(--primary-deep);
  line-height: 1.2;
}

.stat span {
  font-size: 11px;
  color: var(--muted);
  margin-top: 2px;
}

/* 分类树卡片 */
.cat-tree-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 12px;
}

.cat-group {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.cat-group:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.cat-chip-head {
  display: flex;
  align-items: center;
  gap: 8px;
  border: none;
  background: transparent;
  padding: 0;
  font-family: inherit;
  font-size: 14.5px;
  color: var(--ink);
  cursor: pointer;
  text-align: left;
}

.cat-chip-head:hover strong {
  color: var(--primary);
}

.cat-num {
  margin-left: auto;
}

.cat-children {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sub-chip {
  border: 1px solid var(--line);
  background: var(--paper-soft);
  color: var(--ink-soft);
  border-radius: 999px;
  padding: 2px 10px;
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.16s ease;
}

.sub-chip:hover {
  border-color: var(--primary);
  color: var(--primary-deep);
  background: var(--primary-soft);
}

.empty-cat {
  text-align: center;
  padding: 16px;
}

.cat-index {
  font-family: var(--font-serif);
  font-size: 11px;
  color: var(--accent);
  background: var(--accent-soft);
  padding: 1px 7px;
  border-radius: 999px;
}

/* 社区精选双栏 */
.community-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  align-items: start;
}

.mini-lists {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.mini-list-card {
  display: flex;
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.mini-list-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}

.spine-bar {
  width: 6px;
  flex-shrink: 0;
}

.mini-list-body {
  flex: 1;
  min-width: 0;
  padding: 14px 18px;
}

.mini-list-title {
  font-family: var(--font-serif);
  font-size: 15.5px;
  color: var(--ink);
}

.mini-list-card:hover .mini-list-title {
  color: var(--primary);
}

.count-pill {
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  color: var(--ink-soft);
  flex-shrink: 0;
}

.mini-list-body p {
  margin: 5px 0 10px;
}

.mini-posts {
  padding: 4px 18px;
}

.mini-post-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--line);
}

.mini-post-row:last-child {
  border-bottom: none;
}

.mini-post-head {
  gap: 6px;
}

.mini-post-title {
  font-family: var(--font-serif);
  font-size: 14.5px;
  color: var(--ink);
  transition: color 0.16s ease;
}

.mini-post-row:hover .mini-post-title {
  color: var(--primary);
}

.mini-post-meta {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.tag-seal,
.tag-gold,
.tag-board {
  font-size: 10.5px;
  padding: 1px 7px;
  border-radius: 5px;
  font-weight: 600;
  flex-shrink: 0;
}

.tag-seal {
  background: var(--seal-soft);
  color: var(--seal);
}

.tag-gold {
  background: var(--accent-soft);
  color: #936426;
}

.tag-board {
  background: var(--primary-soft);
  color: var(--primary-deep);
}

.row-arrow {
  color: var(--muted);
  font-size: 13px;
  transition: transform 0.18s ease, color 0.18s ease;
}

.mini-post-row:hover .row-arrow {
  transform: translateX(3px);
  color: var(--primary);
}

/* 底部邀请横幅 */
.join {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 30px 34px;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #215347 0%, #153930 100%);
  color: #f9f5eb;
  box-shadow: var(--shadow-md);
  position: relative;
  overflow: hidden;
}

.join::before {
  content: '';
  position: absolute;
  inset: 8px;
  border: 1px solid rgba(216, 182, 121, 0.24);
  border-radius: 14px;
  pointer-events: none;
}

.join-inner {
  max-width: 600px;
  position: relative;
  z-index: 1;
}

.join-kicker {
  display: inline-block;
  font-size: 10.5px;
  letter-spacing: 0.24em;
  color: #e4cb97;
  font-weight: 600;
}

.join h3 {
  color: #fff;
  font-size: 23px;
  margin: 6px 0 8px;
}

.join p {
  margin: 0;
  font-size: 13.5px;
  color: rgba(249, 245, 235, 0.82);
  line-height: 1.8;
}

.join-actions {
  position: relative;
  z-index: 1;
  flex-shrink: 0;
}

.join-primary {
  background: #f5e5c4;
  border-color: #f5e5c4;
  color: var(--primary-deep);
  font-weight: 600;
}

.join-primary:hover {
  background: #fff;
  border-color: #fff;
  color: var(--primary-deep);
}

.join-ghost {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.3);
  color: #fff;
}

.join-ghost:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.5);
  color: #fff;
}

.notice-detail {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.9;
  color: var(--ink-soft);
}

@media (max-width: 960px) {
  .hero,
  .community-grid {
    grid-template-columns: 1fr;
  }
  .hero-main :deep(.el-carousel__container),
  .slide {
    min-height: 290px;
  }
  .slide {
    padding: 24px;
  }
  .slide h2 {
    font-size: 24px;
  }
  .slide-ornament {
    opacity: 0.5;
  }
  .join {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px;
  }
}
</style>
