<template>
  <div v-loading="loading" class="dashboard">
    <div class="stat-grid">
      <div v-for="card in cards" :key="card.label" class="card stat-card">
        <div class="stat-icon" :style="{ background: card.bg, color: card.color }">
          <el-icon :size="22"><component :is="card.icon" /></el-icon>
        </div>
        <div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="muted tiny">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <section class="card pad">
        <div class="flex-between panel-head">
          <h3 class="panel-title">待办事项</h3>
          <el-tag size="small" effect="plain">需要处理</el-tag>
        </div>
        <div class="todo" @click="router.push('/admin/recommends')">
          <div>
            <strong>书籍推荐审核</strong>
            <p class="muted tiny">书友提交的书籍信息等待审核入库</p>
          </div>
          <el-badge :value="stats?.pendingRecommends || 0" :hidden="!stats?.pendingRecommends" type="warning">
            <el-button size="small" round plain>去审核 →</el-button>
          </el-badge>
        </div>
        <div class="todo" @click="router.push('/admin/reports')">
          <div>
            <strong>举报处理</strong>
            <p class="muted tiny">书评 / 帖子 / 书单的违规举报</p>
          </div>
          <el-badge :value="stats?.pendingReports || 0" :hidden="!stats?.pendingReports" type="danger">
            <el-button size="small" round plain>去处理 →</el-button>
          </el-badge>
        </div>
        <div class="todo" @click="router.push('/admin/content')">
          <div>
            <strong>内容治理</strong>
            <p class="muted tiny">书评加精、帖子置顶、违规内容下架</p>
          </div>
          <el-button size="small" round plain>去管理 →</el-button>
        </div>
        <div class="todo" @click="router.push('/admin/logs')">
          <div>
            <strong>操作日志审计</strong>
            <p class="muted tiny">追溯管理员审核、配置与内容治理记录</p>
          </div>
          <el-button size="small" round plain>去查看 →</el-button>
        </div>
      </section>

      <section class="card pad">
        <div class="flex-between panel-head wrap">
          <div>
            <h3 class="panel-title">{{ trendTitle }}</h3>
            <span class="muted tiny">{{ trendSubtitle }}</span>
          </div>
          <el-radio-group v-model="trendRange" size="small" @change="loadStats">
            <el-radio-button value="7d">近 7 天</el-radio-button>
            <el-radio-button value="30d">近 30 天</el-radio-button>
            <el-radio-button value="90d">近一季度</el-radio-button>
          </el-radio-group>
        </div>
        <div class="trend-summary">
          <span>用户 +{{ trendSums.users }}</span>
          <span>书评 +{{ trendSums.reviews }}</span>
          <span>帖子 +{{ trendSums.posts }}</span>
          <span>书单 +{{ trendSums.bookLists }}</span>
        </div>
        <div class="trend-wrap" :class="{ scrollable: trendPoints.length > 14 }">
          <div
            class="trend"
            :class="{
              wide: trendPoints.length > 14,
              medium: trendPoints.length > 7 && trendPoints.length <= 14
            }"
          >
            <div
              v-for="(point, index) in trendPoints"
              :key="point.date"
              class="trend-col"
              :title="`${point.date}\n用户 ${point.users} · 书评 ${point.reviews} · 帖子 ${point.posts} · 书单 ${point.bookLists || 0}`"
            >
              <div class="bars">
                <div class="bar users" :style="{ height: barHeight(point.users) }"></div>
                <div class="bar reviews" :style="{ height: barHeight(point.reviews) }"></div>
                <div class="bar posts" :style="{ height: barHeight(point.posts) }"></div>
                <div class="bar lists" :style="{ height: barHeight(point.bookLists || 0) }"></div>
              </div>
              <span class="muted tiny x-label">{{ showXLabel(index) ? (point.label || point.date.slice(5)) : '' }}</span>
            </div>
          </div>
        </div>
        <div class="legend">
          <span><i class="dot users"></i>用户</span>
          <span><i class="dot reviews"></i>书评</span>
          <span><i class="dot posts"></i>帖子</span>
          <span><i class="dot lists"></i>书单</span>
        </div>
      </section>
    </div>

    <section v-if="stats?.categoryStats?.length" class="card pad cat-dist">
      <div class="flex-between panel-head">
        <h3 class="panel-title">一级分类书籍分布</h3>
        <span class="muted tiny">含二级子分类汇总</span>
      </div>
      <div class="dist-grid">
        <div v-for="cat in stats.categoryStats" :key="cat.id" class="dist-row">
          <span class="small dist-name">{{ cat.name }}</span>
          <div class="dist-track">
            <div class="dist-fill" :style="{ width: catBarWidth(cat.count) }"></div>
          </div>
          <span class="muted tiny dist-val">{{ cat.count }} 本</span>
        </div>
      </div>
    </section>

    <section class="card pad hot">
      <div class="flex-between panel-head">
        <h3 class="panel-title">热门书籍排行</h3>
        <router-link to="/admin/books" class="muted small">书籍管理 →</router-link>
      </div>
      <div class="hot-list">
        <router-link
          v-for="(book, index) in stats?.hotBooks || []"
          :key="book.id"
          :to="`/books/${book.id}`"
          class="hot-item"
        >
          <span class="rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
          <BookCover :book="book" width="38px" radius="5px" />
          <div class="grow">
            <div class="hot-title">{{ book.title }}</div>
            <div class="muted tiny">{{ book.author }} · {{ book.reviewCount }} 书评 · {{ book.markCount }} 标记</div>
          </div>
          <strong class="score">{{ Number(book.avgScore || 0).toFixed(1) }}</strong>
        </router-link>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BookCover from '@/components/BookCover.vue'
import { getStats } from '@/api/admin'
import type { Stats } from '@/types'

const router = useRouter()
const stats = ref<Stats | null>(null)
const loading = ref(false)
const trendRange = ref<'7d' | '30d' | '90d'>('7d')

const trendPoints = computed(() => stats.value?.weeklyTrend || [])

const trendTitle = computed(() => {
  if (trendRange.value === '30d') return '近 30 日新增趋势'
  if (trendRange.value === '90d') return '近一季度新增趋势'
  return '近 7 日新增趋势'
})

const trendSubtitle = computed(() =>
  trendRange.value === '90d' ? '近 90 天按周汇总（用户 / 书评 / 帖子 / 书单）' : '按日统计（用户 / 书评 / 帖子 / 书单）'
)

const trendSums = computed(() => {
  return trendPoints.value.reduce(
    (acc, p) => {
      acc.users += p.users || 0
      acc.reviews += p.reviews || 0
      acc.posts += p.posts || 0
      acc.bookLists += p.bookLists || 0
      return acc
    },
    { users: 0, reviews: 0, posts: 0, bookLists: 0 }
  )
})

const cards = computed(() => [
  { label: '注册用户', value: stats.value?.totalUsers ?? 0, icon: 'User', bg: '#e6f0ec', color: '#245c4f' },
  { label: '在架书籍', value: stats.value?.totalBooks ?? 0, icon: 'Reading', bg: '#f7efe2', color: '#a3712f' },
  { label: '书评总数', value: stats.value?.totalReviews ?? 0, icon: 'ChatDotRound', bg: '#eaeff7', color: '#455c92' },
  { label: '帖子总数', value: stats.value?.totalPosts ?? 0, icon: 'Document', bg: '#faeae7', color: '#b6493b' },
  { label: '公开书单', value: stats.value?.totalBookLists ?? 0, icon: 'Collection', bg: '#eef1e6', color: '#64793f' },
  { label: '今日新用户', value: stats.value?.todayNewUsers ?? 0, icon: 'Plus', bg: '#f1ebf5', color: '#74548a' },
  { label: '今日新书评', value: stats.value?.todayNewReviews ?? 0, icon: 'EditPen', bg: '#f8efe2', color: '#9c6e2f' },
  { label: '待审核推荐', value: stats.value?.pendingRecommends ?? 0, icon: 'Stamp', bg: '#fbeceb', color: '#b6493b' }
])

const maxTrend = computed(() => {
  const points = stats.value?.weeklyTrend || []
  return Math.max(1, ...points.flatMap((p) => [p.users, p.reviews, p.posts, p.bookLists || 0]))
})

const maxCatCount = computed(() => {
  const list = stats.value?.categoryStats || []
  return Math.max(1, ...list.map((c) => c.count))
})

function barHeight(value: number) {
  return `${Math.max(4, (value / maxTrend.value) * 100)}%`
}

function showXLabel(index: number) {
  const len = trendPoints.value.length
  if (len <= 14) return true
  return index % 5 === 0 || index === len - 1
}

function catBarWidth(count: number) {
  return `${Math.max(4, Math.round((count / maxCatCount.value) * 100))}%`
}

async function loadStats() {
  loading.value = true
  try {
    stats.value = await getStats(trendRange.value)
  } finally {
    loading.value = false
  }
}

onMounted(loadStats)
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.stat-value {
  font-family: var(--font-serif);
  font-size: 26px;
  font-weight: 600;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.grid-2 {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
  gap: 18px;
  margin-bottom: 18px;
}

.grid-2 > section {
  min-width: 0;
}

.panel-head {
  margin-bottom: 14px;
}

.panel-title {
  font-size: 16.5px;
  margin: 0;
}

.todo {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 14px;
  border-radius: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  margin-bottom: 10px;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease;
}

.todo:last-child {
  margin-bottom: 0;
}

.todo:hover {
  background: #fff;
  border-color: var(--primary);
}

.todo p {
  margin: 2px 0 0;
}

.trend-summary {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--ink-soft);
}

.trend-wrap {
  max-width: 100%;
  overflow-x: auto;
  padding: 10px 8px 4px;
  border-radius: 12px;
  background:
    repeating-linear-gradient(
      to bottom,
      transparent 0,
      transparent 35px,
      rgba(228, 219, 203, 0.55) 35px,
      rgba(228, 219, 203, 0.55) 36px
    ),
    var(--paper-soft);
  border: 1px solid var(--line);
}

.trend {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  height: 158px;
  padding-top: 8px;
}

.trend.medium {
  gap: 5px;
}

.trend.medium .bars {
  gap: 2px;
}

.trend.medium .bar {
  width: 5px;
  border-radius: 3px 3px 0 0;
}

.trend.wide {
  min-width: 600px;
  gap: 2px;
  padding: 8px 10px 0;
}

.trend.wide .trend-col {
  min-width: 18px;
  flex: 1 0 18px;
}

.trend.wide .bars {
  gap: 1px;
}

.trend.wide .bar {
  width: 3px;
  border-radius: 2px 2px 0 0;
}

.trend.wide .x-label {
  width: 100%;
  display: flex;
  justify-content: center;
  overflow: visible;
  font-size: 10.5px;
}

.trend-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
  height: 100%;
}

.x-label {
  height: 16px;
  line-height: 16px;
  white-space: nowrap;
}

.bars {
  display: flex;
  align-items: flex-end;
  gap: 3px;
  height: 100%;
  width: 100%;
  justify-content: center;
}

.bar {
  width: 8px;
  border-radius: 4px 4px 0 0;
  min-height: 4px;
  transition: opacity 0.15s ease;
}

.bar:hover {
  opacity: 0.8;
}

.bar.users {
  background: #245c4f;
}

.bar.reviews {
  background: #b8833e;
}

.bar.posts {
  background: #677ba8;
}

.legend {
  display: flex;
  gap: 18px;
  margin-top: 12px;
  font-size: 12px;
  color: var(--muted);
}

.legend .dot {
  width: 9px;
  height: 9px;
  border-radius: 3px;
  display: inline-block;
  margin-right: 6px;
}

.dot.users {
  background: #245c4f;
}

.dot.reviews {
  background: #b8833e;
}

.dot.posts {
  background: #677ba8;
}

.bar.lists,
.dot.lists {
  background: #7c9a6d;
}

.cat-dist {
  margin-bottom: 18px;
}

.dist-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px 24px;
}

.dist-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dist-name {
  width: 64px;
  flex-shrink: 0;
  color: var(--ink-soft);
}

.dist-track {
  flex: 1;
  height: 8px;
  border-radius: 999px;
  background: var(--paper-deep);
  overflow: hidden;
}

.dist-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, var(--primary), #4f8578);
}

.dist-val {
  width: 48px;
  text-align: right;
  flex-shrink: 0;
}

.hot-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 8px 26px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 8px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
  transition: background 0.16s ease;
}

.hot-item:hover {
  background: var(--paper-soft);
}

.rank {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: var(--paper-deep);
  color: var(--muted);
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.rank.top {
  background: var(--primary);
  color: #fff;
}

.hot-title {
  font-family: var(--font-serif);
  font-size: 14.5px;
  font-weight: 600;
}

.score {
  color: var(--accent);
  font-family: var(--font-serif);
  font-size: 17px;
}

@media (max-width: 900px) {
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
