<template>
  <div class="page">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">LITERARY FORUM</span>
        <h1>书友论坛</h1>
        <p class="page-hero-sub">聊书、求书、晒书单，和同好安静说说话</p>
      </div>
      <el-button type="primary" round @click="openCreate">
        <el-icon><EditPen /></el-icon>
        <span>发布帖子</span>
      </el-button>
    </header>

    <div class="forum-layout">
      <aside class="boards card">
        <div class="boards-label">话题板块</div>
        <button class="board-item" :class="{ active: !boardId }" @click="selectBoard(undefined)">
          <strong>全部板块</strong>
          <span class="muted tiny">汇集所有沙龙讨论</span>
        </button>
        <button
          v-for="board in boards"
          :key="board.id"
          class="board-item"
          :class="{ active: boardId === board.id }"
          @click="selectBoard(board.id)"
        >
          <strong>{{ board.name }}</strong>
          <span class="muted tiny line-clamp-2">{{ board.description }}</span>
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
            placeholder="搜索标题或内容…"
            clearable
            class="kw"
            @keyup.enter="reload"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button size="small" round type="primary" plain @click="reload">搜索</el-button>
        </div>

        <div v-loading="loading" class="card posts">
          <router-link v-for="post in posts" :key="post.id" :to="`/posts/${post.id}`" class="post-row">
            <el-avatar :size="40" :src="post.avatar || undefined" class="post-avatar">
              {{ firstChar(post.nickname) }}
            </el-avatar>
            <div class="grow">
              <div class="flex wrap post-title-line">
                <span v-if="post.top === 1" class="tag-seal">置顶</span>
                <span v-if="post.featured === 1" class="tag-gold">加精</span>
                <strong class="post-title line-clamp-1">{{ post.title }}</strong>
              </div>
              <div class="muted tiny post-meta">
                <span class="board-chip">{{ post.boardName }}</span>
                <span>{{ post.nickname }}</span>
                <span v-if="post.authorLevel" class="level-pill">Lv.{{ post.authorLevel }}</span>
                <span>·</span>
                <span>{{ timeAgo(post.createTime) }}</span>
              </div>
            </div>
            <div class="post-stats">
              <span title="回复"><el-icon><ChatDotRound /></el-icon>{{ post.replyCount }}</span>
              <span title="浏览"><el-icon><View /></el-icon>{{ post.viewCount }}</span>
              <span title="点赞"><el-icon><Star /></el-icon>{{ post.likeCount }}</span>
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
        <el-button round @click="createVisible = false">取消</el-button>
        <el-button round type="primary" :loading="submitting" @click="submit">发布</el-button>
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
  content: [
    { required: true, message: '请输入内容', trigger: 'blur' },
    { min: 2, max: 20000, message: '内容需为 2-20000 个字符', trigger: 'blur' }
  ]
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
.forum-layout {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: 22px;
  align-items: start;
}

.boards {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  position: sticky;
  top: 88px;
}

.boards-label {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.16em;
  color: var(--muted);
  padding: 4px 10px 8px;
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
  position: relative;
  transition: all 0.18s ease;
}

.board-item:hover {
  background: var(--paper-soft);
}

.board-item.active {
  background: var(--primary-soft);
}

.board-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  bottom: 10px;
  width: 3.5px;
  border-radius: 0 3px 3px 0;
  background: var(--primary);
}

.board-item.active strong {
  color: var(--primary-deep);
}

.board-item strong {
  font-size: 14px;
  color: var(--ink);
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.kw {
  width: 240px;
  margin-left: auto;
}

.posts {
  padding: 6px 20px;
}

.post-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 10px;
  margin: 0 -10px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
  transition: background 0.16s ease;
}

.post-row:last-child {
  border-bottom: none;
}

.post-row:hover {
  background: var(--paper-soft);
}

.post-row:hover .post-title {
  color: var(--primary);
}

.post-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
  border: 1px solid var(--line);
  flex-shrink: 0;
}

.post-title-line {
  gap: 7px;
  margin-bottom: 4px;
}

.tag-seal,
.tag-gold {
  font-size: 10.5px;
  padding: 1px 7px;
  border-radius: 5px;
  font-weight: 600;
}

.tag-seal {
  background: var(--seal-soft);
  color: var(--seal);
}

.tag-gold {
  background: var(--accent-soft);
  color: #936426;
}

.post-title {
  font-size: 15.5px;
  font-family: var(--font-serif);
  color: var(--ink);
  transition: color 0.16s ease;
}

.post-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.board-chip {
  background: var(--paper-soft);
  border: 1px solid var(--line);
  color: var(--ink-soft);
  padding: 0 7px;
  border-radius: 5px;
}

.post-stats {
  display: flex;
  gap: 8px;
  color: var(--muted);
  font-size: 12px;
  flex-shrink: 0;
}

.post-stats span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  padding: 3px 9px;
  border-radius: 999px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 24px;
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
  .boards-label {
    display: none;
  }
  .board-item {
    min-width: 132px;
  }
  .board-item.active::before {
    display: none;
  }
  .post-stats {
    display: none;
  }
  .kw {
    width: 100%;
    margin-left: 0;
  }
}
</style>
