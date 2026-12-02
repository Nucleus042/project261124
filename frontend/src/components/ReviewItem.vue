<template>
  <article class="review-item">
    <div class="review-head">
      <router-link :to="`/users/${review.userId}`">
        <el-avatar :size="38" :src="review.avatar || undefined" class="review-avatar">
          {{ firstChar(review.nickname) }}
        </el-avatar>
      </router-link>
      <div class="grow">
        <div class="flex wrap head-line">
          <router-link :to="`/users/${review.userId}`" class="nick user-link">{{ review.nickname }}</router-link>
          <span v-if="review.authorLevel" class="level-pill">
            Lv.{{ review.authorLevel }} {{ review.authorLevelName }}
          </span>
          <el-rate :model-value="review.score" disabled size="small" />
          <span v-if="review.featured === 1" class="badge badge-featured">加精</span>
          <span v-if="review.longReview" class="badge badge-long">长评</span>
        </div>
        <div class="muted tiny sub-line">
          <router-link v-if="review.bookTitle && showBook" :to="`/books/${review.bookId}`" class="book-link">
            《{{ review.bookTitle }}》
          </router-link>
          <span v-if="review.bookTitle && showBook">·</span>
          <span>{{ timeAgo(review.createTime) }}</span>
        </div>
      </div>
    </div>

    <p class="review-content" :class="{ collapsed: isLongCollapse && !expanded }">
      {{ review.content }}
    </p>
    <button
      v-if="isLongCollapse"
      type="button"
      class="expand-btn"
      @click="expanded = !expanded"
    >
      {{ expanded ? '收起全文' : '展开全文' }}
    </button>

    <div class="review-actions">
      <button type="button" class="pill-action" :class="{ liked: review.liked }" @click="toggleLike">
        <el-icon><StarFilled v-if="review.liked" /><Star v-else /></el-icon>
        <span>{{ review.likeCount || 0 }} 有用</span>
      </button>
      <router-link
        v-if="disableReply"
        :to="`/books/${review.bookId}#reviews`"
        class="pill-action link-action"
      >
        <el-icon><ChatDotRound /></el-icon>
        <span>{{ review.replyCount || 0 }} 回复 · 前往书评区 →</span>
      </router-link>
      <button v-else type="button" class="pill-action" :class="{ open: replyOpen }" @click="toggleReplyBox">
        <el-icon><ChatDotRound /></el-icon>
        <span>{{ review.replyCount || 0 }} 回复</span>
      </button>
      <div class="action-right flex">
        <el-button v-if="store.isAdmin" text size="small" type="warning" @click="toggleFeatured">
          {{ review.featured === 1 ? '取消加精' : '加精' }}
        </el-button>
        <el-button v-if="canEdit" text size="small" type="primary" @click="openEdit">编辑</el-button>
        <el-button v-if="canManage" text size="small" type="danger" @click="remove">删除</el-button>
        <el-button v-if="store.isLogin && review.userId !== store.userInfo?.id" text size="small" @click="reportVisible = true">
          举报
        </el-button>
      </div>
    </div>

    <div v-if="!disableReply && replyOpen" class="reply-box">
      <div v-if="review.replies && review.replies.length" class="reply-list">
        <div v-for="reply in review.replies" :key="reply.id" class="reply-row">
          <div class="reply-main">
            <router-link :to="`/users/${reply.userId}`" class="reply-name user-link">{{ reply.nickname }}</router-link>
            <span v-if="reply.replyToNickname" class="muted tiny"> 回复 {{ reply.replyToNickname }}</span>
            <span class="reply-text">：{{ reply.content }}</span>
            <span class="muted tiny reply-time">{{ timeAgo(reply.createTime) }}</span>
          </div>
          <div class="reply-ops">
            <el-button v-if="store.isLogin" text size="small" @click="startReply(reply)">回复</el-button>
            <el-button
              v-if="canDeleteReply(reply)"
              text
              size="small"
              type="danger"
              @click="removeReply(reply.id)"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>

      <div v-if="store.isLogin">
        <div v-if="replyTarget" class="replying-bar tiny">
          <span>正在回复 {{ replyTarget.nickname }}</span>
          <el-button text size="small" @click="replyTarget = null">取消</el-button>
        </div>
        <div class="reply-input">
          <el-input
            ref="replyInputRef"
            v-model="replyContent"
            size="small"
            maxlength="500"
            :placeholder="replyTarget ? `回复 ${replyTarget.nickname}…` : '写下你的看法…'"
            @keyup.enter="sendReply"
          />
          <el-button size="small" type="primary" :loading="replying" @click="sendReply">发送</el-button>
        </div>
      </div>
      <div v-else class="muted tiny">
        <router-link to="/login" class="book-link">登录</router-link> 后可以回复
      </div>
    </div>

    <ReportDialog
      v-if="reportVisible"
      v-model="reportVisible"
      target-type="review"
      :target-id="review.id"
      :target-title="review.content.slice(0, 30)"
    />

    <el-dialog v-model="editVisible" title="编辑书评" width="500px">
      <el-form label-position="top">
        <el-form-item label="评分">
          <el-rate v-model="editForm.score" show-text :texts="['很差', '较差', '还行', '推荐', '力荐']" />
        </el-form-item>
        <el-form-item label="书评内容">
          <el-input
            v-model="editForm.content"
            type="textarea"
            :rows="5"
            maxlength="5000"
            show-word-limit
            placeholder="请输入 5-5000 字书评内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="editVisible = false">取消</el-button>
        <el-button round type="primary" :loading="editSaving" @click="submitEdit">保存修改</el-button>
      </template>
    </el-dialog>
  </article>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ReportDialog from './ReportDialog.vue'
import { setReviewFeatured } from '@/api/admin'
import { deleteReview, deleteReviewReply, getReviewReplies, likeReview, replyReview, updateReview } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { firstChar, timeAgo } from '@/utils/format'
import type { Review, ReviewReply } from '@/types'

const props = withDefaults(
  defineProps<{ review: Review; showBook?: boolean; canManage?: boolean; disableReply?: boolean }>(),
  { showBook: false, canManage: false, disableReply: false }
)
const emit = defineEmits<{ updated: []; deleted: [] }>()

const store = useUserStore()
const replyOpen = ref(false)
const replyContent = ref('')
const replying = ref(false)
const replyTarget = ref<ReviewReply | null>(null)
const replyInputRef = ref<any>(null)
const reportVisible = ref(false)
const expanded = ref(false)
const editVisible = ref(false)
const editSaving = ref(false)
const editForm = reactive({ score: 5, content: '' })

const isLongCollapse = computed(() => (props.review.content?.length || 0) > 400)
const canEdit = computed(() => store.isLogin && props.review.userId === store.userInfo?.id)

async function toggleReplyBox() {
  replyOpen.value = !replyOpen.value
  if (replyOpen.value && props.review.replies === undefined) {
    props.review.replies = await getReviewReplies(props.review.id)
  }
}

function openEdit() {
  editForm.score = props.review.score
  editForm.content = props.review.content
  editVisible.value = true
}

async function submitEdit() {
  const content = editForm.content.trim()
  if (content.length < 5) {
    ElMessage.warning('书评内容至少 5 个字')
    return
  }
  editSaving.value = true
  try {
    await updateReview(props.review.id, {
      bookId: props.review.bookId,
      score: editForm.score,
      content
    })
    props.review.score = editForm.score
    props.review.content = content
    editVisible.value = false
    ElMessage.success('书评已更新')
    emit('updated')
  } finally {
    editSaving.value = false
  }
}

async function toggleLike() {
  if (!store.isLogin) {
    ElMessage.warning('登录后才能点赞')
    return
  }
  const data = await likeReview(props.review.id)
  props.review.liked = data.liked
  props.review.likeCount = data.likeCount
}

async function toggleFeatured() {
  const next = props.review.featured !== 1
  await setReviewFeatured(props.review.id, next)
  props.review.featured = next ? 1 : 0
  ElMessage.success(next ? '已设为加精书评' : '已取消加精')
  emit('updated')
}

function startReply(reply: ReviewReply) {
  replyTarget.value = reply
  nextTick(() => replyInputRef.value?.focus?.())
}

async function sendReply() {
  const content = replyContent.value.trim()
  if (!content) return
  replying.value = true
  try {
    const reply = await replyReview(props.review.id, {
      content,
      parentId: replyTarget.value?.id
    })
    if (!props.review.replies) props.review.replies = []
    props.review.replies.push(reply)
    props.review.replyCount = (props.review.replyCount || 0) + 1
    replyContent.value = ''
    replyTarget.value = null
    ElMessage.success('回复成功')
  } finally {
    replying.value = false
  }
}

async function remove() {
  try {
    await ElMessageBox.confirm('确定删除这条书评吗？删除后不可恢复。', '删除书评', { type: 'warning' })
  } catch {
    return
  }
  await deleteReview(props.review.id)
  ElMessage.success('已删除')
  emit('deleted')
}

function canDeleteReply(reply: ReviewReply) {
  return store.isLogin && (store.isAdmin || reply.userId === store.userInfo?.id)
}

async function removeReply(replyId: number) {
  try {
    await ElMessageBox.confirm('确定删除这条回复吗？', '删除回复', { type: 'warning' })
  } catch {
    return
  }
  await deleteReviewReply(replyId)
  const latest = await getReviewReplies(props.review.id)
  props.review.replies = latest
  props.review.replyCount = latest.length
  ElMessage.success('回复已删除')
}
</script>

<style scoped>
.review-item {
  padding: 20px 0;
  border-bottom: 1px dashed var(--line);
}

.review-item:last-child {
  border-bottom: none;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.review-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
  border: 1.5px solid var(--line);
  flex-shrink: 0;
}

.head-line {
  gap: 8px;
}

.nick {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--ink);
}

.sub-line {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 2px;
}

.badge {
  font-size: 11px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 999px;
}

.badge-featured {
  background: var(--accent-soft);
  color: #936426;
  border: 1px solid rgba(184, 131, 62, 0.35);
}

.badge-long {
  background: var(--primary-soft);
  color: var(--primary-deep);
  border: 1px solid rgba(36, 92, 79, 0.2);
}

.review-content {
  margin: 14px 0 10px;
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
  line-height: 1.95;
  color: var(--ink-soft);
  font-size: 14.5px;
}

.review-content.collapsed {
  display: -webkit-box;
  -webkit-line-clamp: 6;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.expand-btn {
  border: none;
  background: transparent;
  padding: 0 0 10px;
  color: var(--primary);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
}

.expand-btn:hover {
  text-decoration: underline;
}

.link-action {
  color: var(--primary-deep);
}

.review-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.action-right {
  margin-left: auto;
  gap: 2px;
}

.pill-action {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: 1px solid var(--line);
  background: var(--paper-soft);
  color: var(--muted);
  border-radius: 999px;
  padding: 4px 12px;
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s ease;
}

.pill-action:hover {
  border-color: var(--line-strong);
  color: var(--ink);
  background: #fff;
}

.pill-action.liked {
  background: var(--accent-soft);
  border-color: rgba(184, 131, 62, 0.45);
  color: #9c6a27;
  font-weight: 600;
}

.pill-action.open {
  background: var(--primary-soft);
  border-color: rgba(36, 92, 79, 0.3);
  color: var(--primary-deep);
}

.book-link {
  color: var(--primary);
  font-weight: 500;
}

.book-link:hover {
  text-decoration: underline;
}

.reply-box {
  margin-top: 12px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  border-left: 3px solid var(--primary);
  border-radius: 10px;
  padding: 12px 14px;
}

.reply-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 8px;
}

.reply-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  font-size: 13px;
  padding: 4px 0;
}

.reply-main {
  flex: 1;
  min-width: 0;
  line-height: 1.65;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.reply-name {
  color: var(--primary-deep);
  font-weight: 600;
}

.reply-text {
  color: var(--ink-soft);
  word-break: break-word;
  overflow-wrap: anywhere;
}

.reply-time {
  margin-left: 6px;
}

.reply-ops {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.replying-bar {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--primary);
  margin-bottom: 4px;
}

.reply-input {
  display: flex;
  gap: 8px;
  margin-top: 6px;
}
</style>
