<template>
  <div v-if="post" class="page-narrow">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/forum' }">论坛</el-breadcrumb-item>
      <el-breadcrumb-item>{{ post.boardName }}</el-breadcrumb-item>
    </el-breadcrumb>

    <article class="card post">
      <div class="flex wrap tags">
        <span v-if="post.top === 1" class="tag-seal">置顶</span>
        <span v-if="post.featured === 1" class="tag-gold">加精</span>
        <span class="tag-board">{{ post.boardName }}</span>
        <el-tag v-if="post.status === 0" size="small" type="info" effect="plain">已隐藏</el-tag>
      </div>

      <h1 class="title">{{ post.title }}</h1>

      <div class="meta">
        <router-link :to="`/users/${post.userId}`">
          <el-avatar :size="36" :src="post.avatar || undefined" class="author-avatar">
            {{ firstChar(post.nickname) }}
          </el-avatar>
        </router-link>
        <div>
          <div class="flex wrap">
            <router-link :to="`/users/${post.userId}`" class="small author-name user-link">
              {{ post.nickname }}
            </router-link>
            <span v-if="post.authorLevel" class="level-pill">
              Lv.{{ post.authorLevel }} {{ post.authorLevelName }}
            </span>
          </div>
          <div class="muted tiny">{{ formatDate(post.createTime) }} · {{ post.viewCount }} 次浏览</div>
        </div>
      </div>

      <div class="content">{{ post.content }}</div>

      <div class="post-actions">
        <button type="button" class="like-pill" :class="{ liked: post.liked }" @click="toggleLike">
          <el-icon><StarFilled v-if="post.liked" /><Star v-else /></el-icon>
          <span>{{ post.likeCount }} 赞</span>
        </button>
        <div class="action-right">
          <el-button v-if="canManage" size="small" text type="primary" @click="openEditPost">编辑帖子</el-button>
          <el-button v-if="canManage" size="small" text type="danger" @click="removePost">删除帖子</el-button>
          <el-button v-else-if="store.isLogin" size="small" text @click="reportVisible = true">举报</el-button>
        </div>
      </div>
    </article>

    <section class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">REPLIES</span>
          <h2 class="section-title">全部回复（{{ post.replyCount }}）</h2>
        </div>
      </div>

      <div class="card pad replies">
        <div v-for="(reply, index) in post.replies" :key="reply.id" class="reply">
          <router-link :to="`/users/${reply.userId}`">
            <el-avatar :size="36" :src="reply.avatar || undefined" class="reply-avatar">
              {{ firstChar(reply.nickname) }}
            </el-avatar>
          </router-link>
          <div class="grow">
            <div class="flex-between wrap">
              <div class="flex wrap reply-head">
                <router-link :to="`/users/${reply.userId}`" class="small user-link">
                  <strong>{{ reply.nickname }}</strong>
                </router-link>
                <span v-if="reply.replyToNickname" class="reply-to">回复 @{{ reply.replyToNickname }}</span>
                <span class="muted tiny">{{ timeAgo(reply.createTime) }}</span>
              </div>
              <span class="floor-badge">{{ index + 1 }}F</span>
            </div>
            <p class="reply-content">{{ reply.content }}</p>
            <div class="flex reply-ops">
              <el-button size="small" text @click="replyTo(reply)">回复</el-button>
              <el-button
                v-if="canDeleteReply(reply)"
                size="small"
                text
                type="danger"
                @click="removeReply(reply.id)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>

        <el-empty v-if="!post.replies || !post.replies.length" description="还没有回复，来抢沙发" />
      </div>
    </section>

    <section class="card pad reply-form">
      <template v-if="store.isLogin">
        <div class="flex-between form-head">
          <h3>写下你的回复</h3>
          <span v-if="parentReply" class="replying-tip">
            正在回复 {{ parentReply.nickname }}
            <el-button text size="small" @click="parentReply = null">取消</el-button>
          </span>
        </div>
        <el-input
          ref="replyInputRef"
          v-model="replyContent"
          type="textarea"
          :rows="4"
          maxlength="5000"
          show-word-limit
          :placeholder="parentReply ? `回复 ${parentReply.nickname}…` : '友善交流，理性讨论'"
        />
        <div class="right">
          <el-button type="primary" round :loading="replying" @click="submitReply">发表回复</el-button>
        </div>
      </template>
      <el-empty v-else description="登录后即可参与讨论">
        <el-button type="primary" round @click="router.push({ path: '/login', query: { redirect: route.fullPath } })">
          去登录
        </el-button>
      </el-empty>
    </section>

    <ReportDialog
      v-if="post"
      v-model="reportVisible"
      target-type="post"
      :target-id="post.id"
      :target-title="post.title"
    />

    <el-dialog v-model="editVisible" title="编辑帖子" width="560px">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-position="top">
        <el-form-item label="板块" prop="boardId">
          <el-select v-model="editForm.boardId" placeholder="选择板块" style="width: 100%">
            <el-option v-for="board in boards" :key="board.id" :label="board.name" :value="board.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="editForm.title" maxlength="150" show-word-limit />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="editForm.content" type="textarea" :rows="8" maxlength="20000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="editVisible = false">取消</el-button>
        <el-button round type="primary" :loading="savingEdit" @click="submitEditPost">保存</el-button>
      </template>
    </el-dialog>
  </div>

  <div v-else class="page-narrow loading">
    <el-skeleton :rows="8" animated />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import ReportDialog from '@/components/ReportDialog.vue'
import { deletePost, deleteReply, getBoards, getPost, likePost, replyPost, updatePost } from '@/api/forum'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate, timeAgo } from '@/utils/format'
import type { Board, Post, Reply } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const post = ref<Post | null>(null)
const boards = ref<Board[]>([])
const reportVisible = ref(false)
const editVisible = ref(false)
const savingEdit = ref(false)
const editFormRef = ref<FormInstance>()
const editForm = reactive({ boardId: undefined as number | undefined, title: '', content: '' })
const editRules: FormRules = {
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
const replyContent = ref('')
const replying = ref(false)
const parentReply = ref<Reply | null>(null)
const replyInputRef = ref<any>(null)

const canManage = computed(
  () => store.isLogin && post.value && (store.isAdmin || post.value.userId === store.userInfo?.id)
)

function canDeleteReply(reply: Reply) {
  return store.isLogin && (store.isAdmin || reply.userId === store.userInfo?.id)
}

async function load() {
  post.value = await getPost(route.params.id as string)
}

async function toggleLike() {
  if (!store.isLogin) {
    ElMessage.warning('登录后才能点赞')
    return
  }
  if (!post.value) return
  const data = await likePost(post.value.id)
  post.value.liked = data.liked
  post.value.likeCount = data.likeCount
}

function replyTo(reply: Reply) {
  if (!store.isLogin) {
    ElMessage.warning('登录后才能回复')
    return
  }
  parentReply.value = reply
  replyContent.value = ''
  nextTick(() => {
    replyInputRef.value?.$el?.scrollIntoView?.({ behavior: 'smooth', block: 'center' })
    replyInputRef.value?.focus?.()
  })
}

async function submitReply() {
  if (!post.value) return
  const content = replyContent.value.trim()
  if (!content) {
    ElMessage.warning('回复内容不能为空')
    return
  }
  replying.value = true
  try {
    await replyPost(post.value.id, { content, parentId: parentReply.value?.id })
    ElMessage.success('回复成功')
    replyContent.value = ''
    parentReply.value = null
    await load()
  } finally {
    replying.value = false
  }
}

async function removeReply(id: number) {
  await ElMessageBox.confirm('确定删除这条回复吗？', '删除回复', { type: 'warning' })
  await deleteReply(id)
  ElMessage.success('已删除')
  await load()
}

async function openEditPost() {
  if (!post.value) return
  if (!boards.value.length) {
    boards.value = await getBoards()
  }
  editForm.boardId = post.value.boardId
  editForm.title = post.value.title
  editForm.content = post.value.content
  editVisible.value = true
}

async function submitEditPost() {
  if (!post.value || !editFormRef.value) return
  const valid = await editFormRef.value.validate().catch(() => false)
  if (!valid) return
  savingEdit.value = true
  try {
    await updatePost(post.value.id, {
      boardId: editForm.boardId!,
      title: editForm.title,
      content: editForm.content
    })
    ElMessage.success('帖子已更新')
    editVisible.value = false
    await load()
  } finally {
    savingEdit.value = false
  }
}

async function removePost() {
  if (!post.value) return
  await ElMessageBox.confirm('删除后帖子与全部回复都将下架，确定继续吗？', '删除帖子', {
    type: 'warning'
  })
  await deletePost(post.value.id)
  ElMessage.success('帖子已删除')
  router.push('/forum')
}

watch(
  () => route.params.id,
  (val) => {
    if (route.name === 'post-detail' && val) {
      load()
    }
  }
)

onMounted(load)
</script>

<style scoped>
.crumb {
  margin-bottom: 18px;
}

.post {
  padding: 32px 36px;
  margin-bottom: 34px;
}

.tags {
  margin-bottom: 12px;
  gap: 8px;
}

.tag-seal,
.tag-gold,
.tag-board {
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 6px;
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

.tag-board {
  background: var(--primary-soft);
  color: var(--primary-deep);
}

.title {
  font-size: 30px;
  line-height: 1.42;
  margin-bottom: 16px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--line);
}

.author-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
}

.author-name {
  font-weight: 600;
  color: var(--ink);
}

.content {
  padding: 24px 0;
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 2.05;
  color: var(--ink-soft);
  font-size: 15.5px;
}

.post-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.action-right {
  margin-left: auto;
}

.like-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid var(--line);
  background: var(--paper-soft);
  color: var(--ink-soft);
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 13px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s ease;
}

.like-pill:hover {
  border-color: var(--primary);
  color: var(--primary-deep);
}

.like-pill.liked {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
  font-weight: 500;
}

.replies {
  padding-top: 6px;
  padding-bottom: 6px;
}

.reply {
  display: flex;
  gap: 14px;
  padding: 18px 0;
  border-bottom: 1px dashed var(--line);
}

.reply:last-child {
  border-bottom: none;
}

.reply-avatar {
  background: var(--paper-deep);
  color: var(--ink-soft);
  font-weight: 600;
  flex-shrink: 0;
}

.reply-head {
  gap: 8px;
}

.reply-to {
  font-size: 12px;
  color: var(--primary);
  background: var(--primary-soft);
  padding: 1px 7px;
  border-radius: 999px;
}

.floor-badge {
  font-family: var(--font-serif);
  font-size: 12px;
  color: var(--muted);
  background: var(--paper-soft);
  border: 1px solid var(--line);
  padding: 1px 8px;
  border-radius: 999px;
}

.reply-content {
  margin: 8px 0 4px;
  line-height: 1.9;
  color: var(--ink-soft);
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.reply-ops {
  gap: 4px;
}

.reply-form {
  margin-top: 10px;
}

.form-head {
  margin-bottom: 10px;
}

.form-head h3 {
  font-size: 16px;
}

.replying-tip {
  font-size: 12px;
  color: var(--primary);
}

.right {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.loading {
  padding: 40px 0;
}

@media (max-width: 720px) {
  .post {
    padding: 22px 20px;
  }
  .title {
    font-size: 23px;
  }
}
</style>
