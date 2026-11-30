<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>书友论坛</h1>
        <p class="muted small">聊书、求书、灌水，和同好说说话</p>
      </div>
      <el-button type="primary" round @click="openCreate">
        <el-icon><EditPen /></el-icon>
        发帖
      </el-button>
    </div>

    <div class="forum-layout">
      <aside class="boards card">
        <button class="board-item" :class="{ active: !boardId }" @click="selectBoard(undefined)">
          <strong>全部板块</strong>
          <span class="muted tiny">所有话题</span>
        </button>
        <button
          v-for="board in boards"
          :key="board.id"
          class="board-item"
          :class="{ active: boardId === board.id }"
          @click="selectBoard(board.id)"
        >
          <strong>{{ board.name }}</strong>
          <span class="muted tiny">{{ board.description }}</span>
        </button>
      </aside>

      <section class="post-area">
        <div class="card pad toolbar">
          <el-radio-group v-model="sortBy" size="small" @change="reload">
            <el-radio-button value="latest">最新</el-radio-button>
            <el-radio-button value="hot">最热</el-radio-button>
          </el-radio-group>
          <el-input
            v-model="keyword"
            size="small"
            placeholder="搜索标题或内容"
            clearable
            class="kw"
            @keyup.enter="reload"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button size="small" @click="reload">搜索</el-button>
        </div>

        <div v-loading="loading" class="card posts">
          <router-link v-for="post in posts" :key="post.id" :to="`/posts/${post.id}`" class="post-row">
            <el-avatar :size="38" :src="post.avatar || undefined">{{ firstChar(post.nickname) }}</el-avatar>
            <div class="grow">
              <div class="flex wrap post-title-line">
                <el-tag v-if="post.top === 1" size="small" type="danger" effect="dark">置顶</el-tag>
                <el-tag v-if="post.featured === 1" size="small" type="warning" effect="plain">加精</el-tag>
                <strong class="post-title line-clamp-1">{{ post.title }}</strong>
              </div>
              <div class="muted tiny">
                {{ post.nickname }} · {{ post.boardName }} · {{ timeAgo(post.createTime) }}
              </div>
            </div>
            <div class="post-stats">
              <span><el-icon><ChatDotRound /></el-icon>{{ post.replyCount }}</span>
              <span><el-icon><View /></el-icon>{{ post.viewCount }}</span>
              <span><el-icon><Star /></el-icon>{{ post.likeCount }}</span>
            </div>
          </router-link>

          <el-empty v-if="!posts.length && !loading" description="这个板块还没有帖子" />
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
      </section>
    </div>

    <el-dialog v-model="createVisible" title="发布帖子" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="板块" prop="boardId">
          <el-select v-model="form.boardId" placeholder="选择板块" style="width: 100%">
            <el-option v-for="board in boards" :key="board.id" :label="board.name" :value="board.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="一句话说清你想聊什么" />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            maxlength="20000"
            show-word-limit
            placeholder="展开说说…"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createPost, getBoards, getPosts } from '@/api/forum'
import { useUserStore } from '@/stores/user'
import { firstChar, timeAgo } from '@/utils/format'
import type { Board, Post } from '@/types'

const router = useRouter()
const store = useUserStore()

const boards = ref<Board[]>([])
const posts = ref<Post[]>([])
const boardId = ref<number | undefined>(undefined)
const sortBy = ref('latest')
const keyword = ref('')
const current = ref(1)
const size = 12
const total = ref(0)
const loading = ref(false)

const createVisible = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ boardId: undefined as number | undefined, title: '', content: '' })
const rules: FormRules = {
  boardId: [{ required: true, message: '请选择板块', trigger: 'change' }],
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { min: 2, max: 150, message: '标题需为 2-150 个字符', trigger: 'blur' }
  ],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

async function loadPosts() {
  loading.value = true
  try {
    const data = await getPosts({
      boardId: boardId.value,
      sortBy: sortBy.value,
      keyword: keyword.value || undefined,
      current: current.value,
      size
    })
    posts.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function selectBoard(id?: number) {
  boardId.value = id
  current.value = 1
  loadPosts()
}

function reload() {
  current.value = 1
  loadPosts()
}

function changePage(page: number) {
  current.value = page
  loadPosts()
}

function openCreate() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: '/forum' } })
    return
  }
  form.boardId = boardId.value || boards.value[0]?.id
  form.title = ''
  form.content = ''
  createVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const id = await createPost({ boardId: form.boardId!, title: form.title, content: form.content })
    ElMessage.success('发布成功')
    createVisible.value = false
    router.push(`/posts/${id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  boards.value = await getBoards()
  await loadPosts()
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
  gap: 12px;
}

.page-head h1 {
  font-size: 30px;
}

.forum-layout {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.boards {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  position: sticky;
  top: 86px;
}

.board-item {
  text-align: left;
  border: none;
  background: transparent;
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-family: inherit;
  transition: background 0.18s ease;
}

.board-item:hover {
  background: rgba(47, 111, 95, 0.07);
}

.board-item.active {
  background: var(--primary-soft);
}

.board-item.active strong {
  color: var(--primary-deep);
}

.board-item strong {
  font-size: 14px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.kw {
  width: 220px;
}

.posts {
  padding: 4px 20px;
}

.post-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 15px 0;
  border-bottom: 1px dashed var(--line);
  transition: background 0.16s ease;
}

.post-row:last-child {
  border-bottom: none;
}

.post-row:hover .post-title {
  color: var(--primary-deep);
}

.post-title-line {
  gap: 6px;
}

.post-title {
  font-size: 15px;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
}

.post-stats {
  display: flex;
  gap: 14px;
  color: var(--muted);
  font-size: 12px;
  flex-shrink: 0;
}

.post-stats span {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 22px;
}

@media (max-width: 860px) {
  .forum-layout {
    grid-template-columns: 1fr;
  }
  .boards {
    position: static;
    flex-direction: row;
    overflow-x: auto;
  }
  .board-item {
    min-width: 130px;
  }
  .post-stats {
    display: none;
  }
  .kw {
    width: 100%;
  }
}
</style>
