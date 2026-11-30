<template>
  <article class="review-item">
    <div class="review-head">
      <el-avatar :size="34" :src="review.avatar || undefined">
        {{ firstChar(review.nickname) }}
      </el-avatar>
      <div class="grow">
        <div class="flex wrap">
          <strong class="nick">{{ review.nickname }}</strong>
          <el-rate :model-value="review.score" disabled size="small" />
          <el-tag v-if="review.featured === 1" size="small" effect="plain" type="warning">加精</el-tag>
          <el-tag v-if="review.longReview" size="small" effect="plain">长评</el-tag>
        </div>
        <div class="muted tiny">
          <router-link v-if="review.bookTitle && showBook" :to="`/books/${review.bookId}`" class="book-link">
            《{{ review.bookTitle }}》
          </router-link>
          · {{ timeAgo(review.createTime) }}
        </div>
      </div>
    </div>

    <p class="review-content">{{ review.content }}</p>

    <div class="review-actions">
      <el-button text size="small" :class="{ liked: review.liked }" @click="toggleLike">
        <el-icon><StarFilled v-if="review.liked" /><Star v-else /></el-icon>
        {{ review.likeCount || 0 }} 有用
      </el-button>
      <el-button text size="small" @click="replyOpen = !replyOpen">
        <el-icon><ChatDotRound /></el-icon>
        {{ review.replyCount || 0 }} 回复
      </el-button>
      <el-button v-if="canManage" text size="small" type="danger" @click="remove">删除</el-button>
      <el-button v-else-if="store.isLogin" text size="small" @click="reportVisible = true">举报</el-button>
    </div>

    <div v-if="replyOpen" class="reply-box">
      <div v-if="review.replies && review.replies.length" class="reply-list">
        <div v-for="reply in review.replies" :key="reply.id" class="reply-row">
          <div class="reply-main">
            <span class="reply-name">{{ reply.nickname }}</span>
            <span v-if="reply.replyToNickname" class="muted tiny"> 回复 {{ reply.replyToNickname }}</span>
            <span class="reply-text">：{{ reply.content }}</span>
            <span class="muted tiny reply-time">{{ timeAgo(reply.createTime) }}</span>
          </div>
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
      <div v-if="store.isLogin" class="reply-input">
        <el-input
          v-model="replyContent"
          size="small"
          maxlength="500"
          placeholder="写下你的看法…"
          @keyup.enter="sendReply"
        />
        <el-button size="small" type="primary" :loading="replying" @click="sendReply">发送</el-button>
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
  </article>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ReportDialog from './ReportDialog.vue'
import { deleteReview, deleteReviewReply, getReviewReplies, likeReview, replyReview } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { firstChar, timeAgo } from '@/utils/format'
import type { Review, ReviewReply } from '@/types'

const props = withDefaults(
  defineProps<{ review: Review; showBook?: boolean; canManage?: boolean }>(),
  { showBook: false, canManage: false }
)
const emit = defineEmits<{ updated: []; deleted: [] }>()

const store = useUserStore()
const replyOpen = ref(false)
const replyContent = ref('')
const replying = ref(false)
const reportVisible = ref(false)

async function toggleLike() {
  if (!store.isLogin) {
    ElMessage.warning('登录后才能点赞')
    return
  }
  const data = await likeReview(props.review.id)
  props.review.liked = data.liked
  props.review.likeCount = data.likeCount
}

async function sendReply() {
  const content = replyContent.value.trim()
  if (!content) return
  replying.value = true
  try {
    const reply = await replyReview(props.review.id, { content })
    if (!props.review.replies) props.review.replies = []
    props.review.replies.push(reply)
    props.review.replyCount = (props.review.replyCount || 0) + 1
    replyContent.value = ''
    ElMessage.success('回复成功')
  } finally {
    replying.value = false
  }
}

async function remove() {
  await ElMessageBox.confirm('确定删除这条书评吗？删除后不可恢复。', '删除书评', { type: 'warning' })
  await deleteReview(props.review.id)
  ElMessage.success('已删除')
  emit('deleted')
}

function canDeleteReply(reply: ReviewReply) {
  return store.isLogin && (store.isAdmin || reply.userId === store.userInfo?.id)
}

async function removeReply(replyId: number) {
  await ElMessageBox.confirm('确定删除这条回复吗？', '删除回复', { type: 'warning' })
  await deleteReviewReply(replyId)
  const latest = await getReviewReplies(props.review.id)
  props.review.replies = latest
  props.review.replyCount = latest.length
  ElMessage.success('回复已删除')
}
</script>

<style scoped>
.review-item {
  padding: 18px 0;
  border-bottom: 1px dashed var(--line);
}

.review-head {
  display: flex;
  gap: 10px;
}

.nick {
  font-size: 14px;
}

.review-content {
  margin: 12px 0 6px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.9;
  color: #3b382f;
}

.review-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.review-actions .liked {
  color: var(--accent);
}

.book-link {
  color: var(--primary);
}

.reply-box {
  margin-top: 8px;
  background: #f8f5ee;
  border-radius: 10px;
  padding: 10px 12px;
}

.reply-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 13px;
  padding: 4px 0;
}

.reply-main {
  flex: 1;
  min-width: 0;
}

.reply-name {
  color: var(--primary-deep);
  font-weight: 600;
}

.reply-time {
  margin-left: 6px;
}

.reply-input {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
</style>