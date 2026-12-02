<template>
  <div>
    <el-tabs v-model="tab" @tab-change="onTabChange">
      <el-tab-pane label="书评治理" name="reviews">
        <div class="card pad toolbar">
          <el-select v-model="reviewStatus" placeholder="全部状态" clearable class="sel" @change="reloadReviews">
            <el-option label="正常显示" :value="1" />
            <el-option label="已隐藏" :value="0" />
          </el-select>
          <el-select v-model="reviewFeatured" placeholder="全部加精" clearable class="sel" @change="reloadReviews">
            <el-option label="仅加精" :value="1" />
            <el-option label="未加精" :value="0" />
          </el-select>
          <el-input
            v-model="reviewKeyword"
            placeholder="搜索书评内容"
            clearable
            class="kw"
            @keyup.enter="reloadReviews"
          />
          <el-button @click="reloadReviews">查询</el-button>
        </div>

        <div class="admin-table-card">
          <el-table v-loading="reviewLoading" :data="reviews" stripe>
            <el-table-column label="书评" min-width="300">
              <template #default="{ row }">
                <div class="line-clamp-2 content">{{ row.content }}</div>
                <div class="muted tiny">
                  {{ row.nickname }} ·
                  <router-link :to="`/books/${row.bookId}`" class="book-ref">《{{ row.bookTitle }}》</router-link>
                  · {{ formatDate(row.createTime) }}
                </div>
              </template>
            </el-table-column>
            <el-table-column label="评分" width="90">
              <template #default="{ row }">
                <el-rate :model-value="row.score" disabled size="small" />
              </template>
            </el-table-column>
            <el-table-column prop="likeCount" label="点赞" width="70" />
            <el-table-column label="加精" width="80">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.featured === 1"
                  @change="(value: boolean) => toggleFeatured(row, value)"
                />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
                  {{ row.status === 1 ? '正常' : '隐藏' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button
                  size="small"
                  text
                  type="primary"
                  @click="toggleReviewStatus(row)"
                >
                  {{ row.status === 1 ? '隐藏' : '恢复' }}
                </el-button>
                <el-button size="small" text type="danger" @click="removeReview(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pager">
          <el-pagination
            background
            layout="prev, pager, next, total"
            :total="reviewTotal"
            :page-size="pageSize"
            :current-page="reviewPage"
            @current-change="changeReviewPage"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="帖子治理" name="posts">
        <div class="card pad toolbar">
          <el-input
            v-model="postKeyword"
            placeholder="搜索帖子标题"
            clearable
            class="kw"
            @keyup.enter="reloadPosts"
          />
          <el-button @click="reloadPosts">查询</el-button>
        </div>

        <div class="admin-table-card">
          <el-table v-loading="postLoading" :data="posts" stripe>
            <el-table-column label="帖子" min-width="260">
              <template #default="{ row }">
                <div class="title line-clamp-1">{{ row.title }}</div>
                <div class="muted tiny">
                  {{ row.boardName }} · {{ row.nickname }} · {{ formatDate(row.createTime) }}
                </div>
              </template>
            </el-table-column>
            <el-table-column label="回复/浏览" width="110">
              <template #default="{ row }">{{ row.replyCount }} / {{ row.viewCount }}</template>
            </el-table-column>
            <el-table-column label="置顶" width="70">
              <template #default="{ row }">
                <el-switch :model-value="row.top === 1" @change="(v: boolean) => togglePost(row, { top: v ? 1 : 0 })" />
              </template>
            </el-table-column>
            <el-table-column label="加精" width="70">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.featured === 1"
                  @change="(v: boolean) => togglePost(row, { featured: v ? 1 : 0 })"
                />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
                  {{ row.status === 1 ? '正常' : '隐藏' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="togglePostStatus(row)">
                  {{ row.status === 1 ? '隐藏' : '恢复' }}
                </el-button>
                <el-button size="small" text type="danger" @click="removePost(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pager">
          <el-pagination
            background
            layout="prev, pager, next, total"
            :total="postTotal"
            :page-size="pageSize"
            :current-page="postPage"
            @current-change="changePostPage"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="书单治理" name="booklists">
        <div class="card pad toolbar">
          <el-input
            v-model="listKeyword"
            placeholder="搜索书单标题"
            clearable
            class="kw"
            @keyup.enter="reloadBookLists"
          />
          <el-button @click="reloadBookLists">查询</el-button>
        </div>

        <div class="admin-table-card">
          <el-table v-loading="listLoading" :data="bookLists" stripe>
            <el-table-column label="书单" min-width="240">
              <template #default="{ row }">
                <div class="title">{{ row.title }}</div>
                <div class="muted tiny">{{ row.nickname }} · {{ row.itemCount }} 本</div>
              </template>
            </el-table-column>
            <el-table-column label="可见性" width="100">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="row.isPublic === 1 ? 'success' : 'info'">
                  {{ row.isPublic === 1 ? '公开' : '私密' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="subscribeCount" label="订阅" width="80" />
            <el-table-column label="创建时间" width="165">
              <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text @click="router.push(`/booklists/${row.id}`)">查看</el-button>
                <el-button size="small" text type="danger" @click="removeBookList(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pager">
          <el-pagination
            background
            layout="prev, pager, next, total"
            :total="listTotal"
            :page-size="pageSize"
            :current-page="listPage"
            @current-change="changeListPage"
          />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteAdminBookList,
  deleteAdminPost,
  deleteAdminReview,
  getAdminBookLists,
  getAdminPosts,
  getAdminReviews,
  setReviewFeatured,
  setReviewStatus,
  updateAdminPost
} from '@/api/admin'
import { formatDate } from '@/utils/format'
import type { BookList, Post, Review } from '@/types'

const router = useRouter()
const tab = ref('reviews')
const pageSize = 10

const reviews = ref<Review[]>([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewStatus = ref<number | undefined>(undefined)
const reviewFeatured = ref<number | undefined>(undefined)
const reviewKeyword = ref('')
const reviewLoading = ref(false)

const posts = ref<Post[]>([])
const postTotal = ref(0)
const postPage = ref(1)
const postKeyword = ref('')
const postLoading = ref(false)

const bookLists = ref<BookList[]>([])
const listTotal = ref(0)
const listPage = ref(1)
const listKeyword = ref('')
const listLoading = ref(false)

async function loadReviews() {
  reviewLoading.value = true
  try {
    const data = await getAdminReviews({
      status: reviewStatus.value,
      featured: reviewFeatured.value,
      keyword: reviewKeyword.value || undefined,
      current: reviewPage.value,
      size: pageSize
    })
    reviews.value = data.records
    reviewTotal.value = data.total
  } finally {
    reviewLoading.value = false
  }
}

function reloadReviews() {
  reviewPage.value = 1
  loadReviews()
}

function changeReviewPage(page: number) {
  reviewPage.value = page
  loadReviews()
}

async function toggleReviewStatus(row: Review) {
  const next = row.status === 1 ? 0 : 1
  await setReviewStatus(row.id, next)
  row.status = next
  ElMessage.success(next === 1 ? '已恢复显示' : '已隐藏')
}

async function toggleFeatured(row: Review, value: boolean) {
  await setReviewFeatured(row.id, value)
  row.featured = value ? 1 : 0
  ElMessage.success(value ? '已加精' : '已取消加精')
}

async function removeReview(row: Review) {
  await ElMessageBox.confirm('确定删除这条书评吗？删除后不可恢复。', '删除书评', { type: 'warning' })
  await deleteAdminReview(row.id)
  ElMessage.success('已删除')
  await loadReviews()
}

async function loadPosts() {
  postLoading.value = true
  try {
    const data = await getAdminPosts({
      keyword: postKeyword.value || undefined,
      current: postPage.value,
      size: pageSize
    })
    posts.value = data.records
    postTotal.value = data.total
  } finally {
    postLoading.value = false
  }
}

function reloadPosts() {
  postPage.value = 1
  loadPosts()
}

function changePostPage(page: number) {
  postPage.value = page
  loadPosts()
}

async function togglePost(row: Post, data: { featured?: number; top?: number }) {
  await updateAdminPost(row.id, data)
  if (data.featured !== undefined) row.featured = data.featured
  if (data.top !== undefined) row.top = data.top
  ElMessage.success('已更新')
}

async function togglePostStatus(row: Post) {
  const next = row.status === 1 ? 0 : 1
  await updateAdminPost(row.id, { status: next })
  row.status = next
  ElMessage.success(next === 1 ? '已恢复显示' : '已隐藏')
}

async function removePost(row: Post) {
  await ElMessageBox.confirm('删除帖子会同时下架其全部回复，确定继续吗？', '删除帖子', { type: 'warning' })
  await deleteAdminPost(row.id)
  ElMessage.success('已删除')
  await loadPosts()
}

async function loadBookLists() {
  listLoading.value = true
  try {
    const data = await getAdminBookLists({
      keyword: listKeyword.value || undefined,
      current: listPage.value,
      size: pageSize
    })
    bookLists.value = data.records
    listTotal.value = data.total
  } finally {
    listLoading.value = false
  }
}

function reloadBookLists() {
  listPage.value = 1
  loadBookLists()
}

function changeListPage(page: number) {
  listPage.value = page
  loadBookLists()
}

async function removeBookList(row: BookList) {
  await ElMessageBox.confirm(`确定删除书单「${row.title}」吗？`, '删除书单', { type: 'warning' })
  await deleteAdminBookList(row.id)
  ElMessage.success('已删除')
  await loadBookLists()
}

function onTabChange(name: string | number) {
  if (name === 'posts' && !posts.value.length) loadPosts()
  if (name === 'booklists' && !bookLists.value.length) loadBookLists()
}

onMounted(() => {
  loadReviews()
  loadPosts()
  loadBookLists()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.kw {
  width: 240px;
}

.sel {
  width: 130px;
}

.content {
  font-size: 13px;
  color: #4a4538;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.book-ref {
  color: var(--primary);
}

.book-ref:hover {
  text-decoration: underline;
}

.title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
