<template>
  <div class="page">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">MESSAGE CENTER</span>
        <h1>消息中心</h1>
        <p class="page-hero-sub">查看互动提醒、审核反馈与书友私信</p>
      </div>
    </header>

    <el-tabs v-model="tab" @tab-change="onTabChange">
      <el-tab-pane name="notifications">
        <template #label>
          <span>站内通知</span>
          <el-badge v-if="store.unreadNotifications > 0" :value="store.unreadNotifications" class="tab-badge" />
        </template>

        <div class="card pad toolbar">
          <el-select v-model="noticeType" placeholder="全部类型" clearable class="sel" @change="reloadNotifications">
            <el-option label="书评回复" value="review_reply" />
            <el-option label="帖子回复" value="post_reply" />
            <el-option label="点赞提醒" value="review_like" />
            <el-option label="帖子点赞" value="post_like" />
            <el-option label="新关注" value="follow" />
            <el-option label="推荐审核" value="recommend" />
            <el-option label="加精通知" value="review_featured" />
            <el-option label="举报反馈" value="report" />
          </el-select>
          <el-button round plain @click="readAll">全部标为已读</el-button>
        </div>

        <div v-loading="noticeLoading" class="card pad">
          <div
            v-for="item in notifications"
            :key="item.id"
            class="notice-row"
            :class="{ unread: item.isRead === 0 }"
            @click="openNotification(item)"
          >
            <el-avatar :size="38" :src="item.actorAvatar || undefined" class="n-avatar">
              {{ firstChar(item.actorNickname || '系') }}
            </el-avatar>
            <div class="grow">
              <div class="flex wrap">
                <span v-if="item.isRead === 0" class="unread-dot"></span>
                <strong class="n-title">{{ item.title }}</strong>
                <span class="muted tiny">{{ timeAgo(item.createTime) }}</span>
              </div>
              <p v-if="item.content" class="muted small n-content line-clamp-2">{{ item.content }}</p>
            </div>
            <el-button text size="small" type="danger" @click.stop="removeNotification(item.id)">删除</el-button>
          </div>
          <el-empty v-if="!notifications.length && !noticeLoading" description="暂无站内通知" />
          <div v-if="noticeTotal > noticeSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="noticeTotal"
              :page-size="noticeSize"
              :current-page="noticePage"
              @current-change="(p: number) => { noticePage = p; loadNotifications() }"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane name="dm">
        <template #label>
          <span>书友私信</span>
          <el-badge v-if="store.unreadMessages > 0" :value="store.unreadMessages" class="tab-badge" />
        </template>

        <div class="dm-shell card">
          <aside class="conv-list">
            <div class="conv-head">会话列表</div>
            <div v-loading="convLoading" class="conv-items">
              <button
                v-for="conv in conversations"
                :key="conv.peerId"
                type="button"
                class="conv-item"
                :class="{ active: activePeerId === conv.peerId }"
                @click="selectPeer(conv.peerId)"
              >
                <el-badge :value="conv.unreadCount" :hidden="!conv.unreadCount" :max="99">
                  <el-avatar :size="38" :src="conv.peerAvatar || undefined" class="n-avatar">
                    {{ firstChar(conv.peerNickname) }}
                  </el-avatar>
                </el-badge>
                <div class="grow conv-info">
                  <div class="flex-between">
                    <strong class="line-clamp-1">{{ conv.peerNickname }}</strong>
                    <span class="muted tiny">{{ timeAgo(conv.lastTime) }}</span>
                  </div>
                  <div class="muted tiny line-clamp-1">{{ conv.lastMessage || '开始对话…' }}</div>
                </div>
              </button>
              <el-empty v-if="!conversations.length && !convLoading" :image-size="60" description="暂无私信对话" />
            </div>
          </aside>

          <section class="chat-pane">
            <template v-if="activePeerId">
              <div class="chat-head flex-between">
                <router-link :to="`/users/${activePeerId}`" class="flex">
                  <el-avatar :size="30" :src="activePeerAvatar || undefined" class="n-avatar">
                    {{ firstChar(activePeerName) }}
                  </el-avatar>
                  <strong class="user-link">{{ activePeerName }}</strong>
                  <span v-if="activePeerLevel" class="level-pill">
                    Lv.{{ activePeerLevel }} {{ activePeerLevelName }}
                  </span>
                </router-link>
                <router-link :to="`/users/${activePeerId}`" class="muted tiny">查看主页 →</router-link>
              </div>

              <div ref="chatBodyRef" v-loading="msgLoading" class="chat-body">
                <div
                  v-for="msg in messages"
                  :key="msg.id"
                  class="msg-row"
                  :class="{ mine: msg.mine }"
                >
                  <router-link v-if="!msg.mine" :to="`/users/${activePeerId}`" class="msg-avatar-link">
                    <el-avatar
                      :size="34"
                      :src="msg.senderAvatar || activePeerAvatar || undefined"
                      class="msg-avatar"
                    >
                      {{ firstChar(msg.senderNickname || activePeerName) }}
                    </el-avatar>
                  </router-link>
                  <div class="bubble">
                    <div class="bubble-text">{{ msg.content }}</div>
                    <div class="bubble-time">{{ formatDate(msg.createTime) }}</div>
                  </div>
                  <router-link v-if="msg.mine" to="/profile" class="msg-avatar-link">
                    <el-avatar
                      :size="34"
                      :src="store.userInfo?.avatar || msg.senderAvatar || undefined"
                      class="msg-avatar mine-avatar"
                    >
                      {{ firstChar(store.displayName || msg.senderNickname) }}
                    </el-avatar>
                  </router-link>
                </div>
                <el-empty v-if="!messages.length && !msgLoading" :image-size="56" description="发送第一条私信打个招呼吧" />
              </div>

              <div class="chat-input">
                <el-input
                  v-model="draft"
                  type="textarea"
                  :rows="2"
                  maxlength="1000"
                  placeholder="输入私信内容，Ctrl + Enter 发送…"
                  @keyup.ctrl.enter="send"
                />
                <el-button type="primary" round :loading="sending" @click="send">发送</el-button>
              </div>
            </template>
            <div v-else class="chat-empty">
              <el-empty description="选择左侧会话或前往书友主页发起私信" />
            </div>
          </section>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  deleteNotification,
  getConversations,
  getMessagesWith,
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  sendMessage
} from '@/api/message'
import { getPublicUser } from '@/api/social'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate, timeAgo } from '@/utils/format'
import type { Conversation, NotificationItem, PrivateMessage } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const tab = ref('notifications')

// Notifications
const notifications = ref<NotificationItem[]>([])
const noticeType = ref<string | undefined>(undefined)
const noticePage = ref(1)
const noticeSize = 12
const noticeTotal = ref(0)
const noticeLoading = ref(false)

// DM
const conversations = ref<Conversation[]>([])
const convLoading = ref(false)
const activePeerId = ref<number | null>(null)
const peerFallback = ref<{ nickname: string; avatar?: string; level?: number; levelName?: string } | null>(null)
const messages = ref<PrivateMessage[]>([])
const msgLoading = ref(false)
const draft = ref('')
const sending = ref(false)
const chatBodyRef = ref<HTMLElement | null>(null)

const activeConv = computed(() => conversations.value.find((c) => c.peerId === activePeerId.value) || null)
const activePeerName = computed(() => activeConv.value?.peerNickname || peerFallback.value?.nickname || '书友')
const activePeerAvatar = computed(() => activeConv.value?.peerAvatar || peerFallback.value?.avatar || '')
const activePeerLevel = computed(() => activeConv.value?.peerLevel || peerFallback.value?.level)
const activePeerLevelName = computed(() => activeConv.value?.peerLevelName || peerFallback.value?.levelName)

async function loadNotifications() {
  noticeLoading.value = true
  try {
    const data = await getNotifications({
      type: noticeType.value || undefined,
      current: noticePage.value,
      size: noticeSize
    })
    notifications.value = data.records
    noticeTotal.value = data.total
  } finally {
    noticeLoading.value = false
  }
}

function reloadNotifications() {
  noticePage.value = 1
  loadNotifications()
}

async function readAll() {
  await markAllNotificationsRead()
  notifications.value.forEach((n) => (n.isRead = 1))
  await store.fetchUnread()
  ElMessage.success('已全部标为已读')
}

async function openNotification(item: NotificationItem) {
  if (item.isRead === 0) {
    await markNotificationRead(item.id)
    item.isRead = 1
    await store.fetchUnread()
  }
  if (item.targetType === 'book' && item.targetId) {
    router.push(`/books/${item.targetId}`)
  } else if (item.targetType === 'post' && item.targetId) {
    router.push(`/posts/${item.targetId}`)
  } else if (item.targetType === 'book_list' && item.targetId) {
    router.push(`/booklists/${item.targetId}`)
  } else if (item.targetType === 'user' && item.targetId) {
    router.push(`/users/${item.targetId}`)
  } else if (item.targetType === 'recommend') {
    router.push('/recommend')
  }
}

async function removeNotification(id: number) {
  await deleteNotification(id)
  await loadNotifications()
  await store.fetchUnread()
}

async function loadConversations() {
  convLoading.value = true
  try {
    conversations.value = await getConversations()
  } finally {
    convLoading.value = false
  }
}

async function selectPeer(peerId: number) {
  activePeerId.value = peerId
  msgLoading.value = true
  try {
    const data = await getMessagesWith(peerId, { current: 1, size: 50 })
    messages.value = data.records
    const conv = conversations.value.find((c) => c.peerId === peerId)
    if (conv) conv.unreadCount = 0
    await store.fetchUnread()
    await nextTick()
    scrollToBottom()
  } finally {
    msgLoading.value = false
  }
}

async function startWithUser(peerId: number) {
  await loadConversations()
  if (!conversations.value.some((c) => c.peerId === peerId)) {
    try {
      const profile = await getPublicUser(peerId)
      peerFallback.value = {
        nickname: profile.nickname,
        avatar: profile.avatar,
        level: profile.level,
        levelName: profile.levelName
      }
      conversations.value.unshift({
        peerId: profile.id,
        peerNickname: profile.nickname,
        peerAvatar: profile.avatar,
        peerLevel: profile.level,
        peerLevelName: profile.levelName,
        lastMessage: '',
        lastTime: '',
        unreadCount: 0
      })
    } catch {
      return
    }
  }
  await selectPeer(peerId)
}

async function send() {
  if (!activePeerId.value) return
  const text = draft.value.trim()
  if (!text) return
  sending.value = true
  try {
    const msg = await sendMessage({ receiverId: activePeerId.value, content: text })
    messages.value.push(msg)
    draft.value = ''
    const conv = conversations.value.find((c) => c.peerId === activePeerId.value)
    if (conv) {
      conv.lastMessage = msg.content
      conv.lastTime = msg.createTime
    }
    await nextTick()
    scrollToBottom()
  } finally {
    sending.value = false
  }
}

function scrollToBottom() {
  if (chatBodyRef.value) {
    chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight
  }
}

function onTabChange(name: string | number) {
  if (name === 'dm' && !conversations.value.length) {
    loadConversations()
  }
}

async function applyRouteQuery() {
  if (route.query.tab === 'dm') {
    tab.value = 'dm'
    const targetId = route.query.userId ? Number(route.query.userId) : undefined
    if (targetId && targetId !== store.userInfo?.id) {
      await startWithUser(targetId)
    } else {
      await loadConversations()
    }
  }
}

watch(
  () => route.query,
  () => {
    if (route.name === 'messages') {
      applyRouteQuery()
    }
  }
)

onMounted(async () => {
  await loadNotifications()
  await applyRouteQuery()
})
</script>

<style scoped>
.tab-badge {
  margin-left: 6px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.sel {
  width: 150px;
}

.notice-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 10px;
  margin: 0 -10px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
  cursor: pointer;
  transition: background 0.16s ease;
}

.notice-row:last-child {
  border-bottom: none;
}

.notice-row:hover {
  background: var(--paper-soft);
}

.notice-row.unread {
  background: rgba(36, 92, 79, 0.04);
}

.unread-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--seal);
}

.n-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
  flex-shrink: 0;
}

.n-title {
  font-size: 14.5px;
  color: var(--ink);
}

.n-content {
  margin: 4px 0 0;
}

.dm-shell {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  min-height: 500px;
  overflow: hidden;
}

.conv-list {
  border-right: 1px solid var(--line);
  background: var(--paper-soft);
  display: flex;
  flex-direction: column;
}

.conv-head {
  padding: 14px 16px;
  font-weight: 600;
  font-size: 13.5px;
  border-bottom: 1px solid var(--line);
}

.conv-items {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.conv-item {
  width: 100%;
  border: none;
  background: transparent;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border-radius: 10px;
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: background 0.16s ease;
}

.conv-item:hover {
  background: rgba(36, 92, 79, 0.06);
}

.conv-item.active {
  background: var(--primary-soft);
}

.conv-info {
  min-width: 0;
}

.chat-pane {
  display: flex;
  flex-direction: column;
  height: 520px;
}

.chat-head {
  padding: 14px 20px;
  border-bottom: 1px solid var(--line);
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.msg-row {
  display: flex;
  align-items: flex-end;
  justify-content: flex-start;
  gap: 10px;
}

.msg-row.mine {
  justify-content: flex-end;
}

.msg-avatar-link {
  flex-shrink: 0;
  display: inline-flex;
}

.msg-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-size: 13px;
  font-weight: 600;
  border: 1px solid var(--line);
}

.msg-avatar.mine-avatar {
  background: var(--primary);
  color: #fff;
}

.bubble {
  max-width: 72%;
  padding: 10px 14px;
  border-radius: 14px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
}

.msg-row.mine .bubble {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
}

.bubble-text {
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
  font-size: 14px;
  line-height: 1.6;
}

.bubble-time {
  font-size: 10.5px;
  opacity: 0.72;
  margin-top: 4px;
  text-align: right;
}

.chat-input {
  padding: 12px 18px;
  border-top: 1px solid var(--line);
  display: flex;
  align-items: flex-end;
  gap: 10px;
  background: var(--paper-soft);
}

.chat-empty {
  flex: 1;
  display: grid;
  place-items: center;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

@media (max-width: 760px) {
  .dm-shell {
    grid-template-columns: 1fr;
  }
  .conv-list {
    border-right: none;
    border-bottom: 1px solid var(--line);
    max-height: 220px;
  }
  .chat-pane {
    height: 420px;
  }
}
</style>
