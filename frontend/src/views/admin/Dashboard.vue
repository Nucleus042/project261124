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
        <div class="flex-between">
          <h3 class="panel-title">待办事项</h3>
          <el-tag size="small" effect="plain">需要处理</el-tag>
        </div>
        <div class="todo" @click="router.push('/admin/recommends')">
          <div>
            <strong>书籍推荐审核</strong>
            <p class="muted tiny">书友提交的书籍信息等待审核入库</p>
          </div>
          <el-badge :value="stats?.pendingRecommends || 0" :hidden="!stats?.pendingRecommends" type="warning">
            <el-button size="small" text>去审核 →</el-button>
          </el-badge>
        </div>
        <div class="todo" @click="router.push('/admin/reports')">
          <div>
            <strong>举报处理</strong>
            <p class="muted tiny">书评 / 帖子 / 书单的违规举报</p>
          </div>
          <el-badge :value="stats?.pendingReports || 0" :hidden="!stats?.pendingReports" type="danger">
            <el-button size="small" text>去处理 →</el-button>
          </el-badge>
        </div>
        <div class="todo" @click="router.push('/admin/content')">
          <div>
            <strong>内容治理</strong>
            <p class="muted tiny">书评加精、帖子置顶、违规内容下架</p>
          </div>
          <el-button size="small" text>去管理 →</el-button>
        </div>
      </section>

      <section class="card pad">
        <div class="flex-between">
          <h3 class="panel-title">近 7 日新增</h3>
          <span class="muted tiny">用户 / 书评 / 帖子</span>
        </div>
        <div class="trend">
          <div v-for="point in stats?.weeklyTrend || []" :key="point.date" class="trend-col">
            <div class="bars">
              <div class="bar users" :style="{ height: barHeight(point.users) }" :title="`用户 ${point.users}`"></div>
              <div class="bar reviews" :style="{ height: barHeight(point.reviews) }" :title="`书评 ${point.reviews}`"></div>
              <div class="bar posts" :style="{ height: barHeight(point.posts) }" :title="`帖子 ${point.posts}`"></div>
            </div>
            <span class="muted tiny">{{ point.date.slice(5) }}</span>
          </div>
        </div>
        <div class="legend">
          <span><i class="dot users"></i>用户</span>
          <span><i class="dot reviews"></i>书评</span>
          <span><i class="dot posts"></i>帖子</span>
        </div>
      </section>
    </div>

    <section class="card pad hot">
      <div class="flex-between">
        <h3 class="panel-title">热门书籍</h3>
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
import { getStats } from '@/api/admin'
import type { Stats } from '@/types'

const router = useRouter()
const stats = ref<Stats | null>(null)
const loading = ref(false)

const cards = computed(() => [
  { label: '注册用户', value: stats.value?.totalUsers ?? 0, icon: 'User', bg: '#e6efeb', color: '#2f6f5f' },
  { label: '在架书籍', value: stats.value?.totalBooks ?? 0, icon: 'Reading', bg: '#f3ece0', color: '#9a7638' },
  { label: '书评总数', value: stats.value?.totalReviews ?? 0, icon: 'ChatDotRound', bg: '#eaeef7', color: '#4a5f92' },
  { label: '帖子总数', value: stats.value?.totalPosts ?? 0, icon: 'Document', bg: '#f6eae8', color: '#a2544a' },
  { label: '公开书单', value: stats.value?.totalBookLists ?? 0, icon: 'Collection', bg: '#eef0e6', color: '#6a7b45' },
  { label: '今日新用户', value: stats.value?.todayNewUsers ?? 0, icon: 'Plus', bg: '#f0eaf4', color: '#7a5a8c' },
  { label: '今日新书评', value: stats.value?.todayNewReviews ?? 0, icon: 'EditPen', bg: '#f7efe2', color: '#a0763a' },
  { label: '待审核推荐', value: stats.value?.pendingRecommends ?? 0, icon: 'Stamp', bg: '#fbeceb', color: '#b05a4d' }
])

const maxTrend = computed(() => {
  const points = stats.value?.weeklyTrend || []
  return Math.max(1, ...points.flatMap((p) => [p.users, p.reviews, p.posts]))
})

function barHeight(value: number) {
  return `${Math.max(3, (value / maxTrend.value) * 100)}%`
}

onMounted(async () => {
  loading.value = true
  try {
    stats.value = await getStats()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: grid;
  place-items: center;
}

.stat-value {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 24px;
  line-height: 1.2;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.panel-title {
  font-size: 16px;
  margin-bottom: 12px;
}

.todo {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px;
  border-radius: 10px;
  border: 1px dashed var(--line);
  margin-bottom: 10px;
  cursor: pointer;
  transition: background 0.16s ease;
}

.todo:hover {
  background: #faf7f0;
}

.todo p {
  margin: 2px 0 0;
}

.trend {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  height: 150px;
  padding-top: 8px;
}

.trend-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex: 1;
  height: 100%;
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
  width: 7px;
  border-radius: 3px 3px 0 0;
  min-height: 3px;
}

.bar.users {
  background: #2f6f5f;
}

.bar.reviews {
  background: #b98b4b;
}

.bar.posts {
  background: #7a8bb5;
}

.legend {
  display: flex;
  gap: 16px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--muted);
}

.legend .dot {
  width: 8px;
  height: 8px;
  border-radius: 2px;
  display: inline-block;
  margin-right: 5px;
}

.dot.users {
  background: #2f6f5f;
}

.dot.reviews {
  background: #b98b4b;
}

.dot.posts {
  background: #7a8bb5;
}

.hot-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 4px 24px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
}

.rank {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: #f1ece1;
  color: #8a7f6a;
  display: grid;
  place-items: center;
  font-size: 12px;
  flex-shrink: 0;
}

.rank.top {
  background: var(--primary);
  color: #fff;
}

.hot-title {
  font-size: 14px;
}

.score {
  color: var(--accent);
  font-family: 'Noto Serif SC', 'Songti SC', serif;
}

@media (max-width: 900px) {
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
