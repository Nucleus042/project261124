<template>
  <div v-if="store.userInfo" class="page">
    <section class="card profile-card">
      <div class="profile-banner"></div>
      <div class="profile-body">
        <div class="profile-main">
          <el-avatar :size="84" :src="store.userInfo.avatar || undefined" class="avatar">
            {{ firstChar(store.displayName) }}
          </el-avatar>
          <div class="grow">
            <div class="flex wrap">
              <h1 class="name">{{ store.displayName }}</h1>
              <el-tag v-if="store.isSuperAdmin" size="small" type="warning" effect="dark">超级管理员</el-tag>
              <el-tag v-else-if="store.userInfo.admin" size="small" type="success" effect="plain">管理员</el-tag>
              <el-tag v-else size="small" effect="plain">书友</el-tag>
              <span class="level-pill">
                Lv.{{ store.userInfo.level || 1 }} {{ store.userInfo.levelName || '初入书斋' }}
              </span>
              <span class="points-pill">积分 {{ store.userInfo.points }}</span>
            </div>
            <div v-if="store.userInfo.nextLevelPoints" class="level-progress">
              <el-progress :percentage="levelPercent" :stroke-width="6" :show-text="false" color="#245c4f" />
              <span class="muted tiny">
                距离下一级还差 {{ Math.max(0, store.userInfo.nextLevelPoints - store.userInfo.points) }} 积分
              </span>
            </div>
            <p class="muted small bio">{{ store.userInfo.bio || '这个人很懒，还没有写简介。' }}</p>
            <div class="muted tiny">
              @{{ store.userInfo.username }}
              <template v-if="store.userInfo.email"> · {{ store.userInfo.email }}</template>
              · 加入于 {{ formatDate(store.userInfo.createTime) }}
            </div>
          </div>
          <div class="actions">
            <el-button round @click="openProfile">编辑资料</el-button>
            <el-button round @click="passwordVisible = true">修改密码</el-button>
            <el-button round type="primary" plain @click="router.push('/marks')">我的标记</el-button>
            <el-button round type="primary" @click="router.push('/recommend')">推荐书籍</el-button>
          </div>
        </div>

        <div class="profile-stats">
          <button type="button" class="p-stat" :class="{ active: tab === 'reviews' }" @click="tab = 'reviews'">
            <strong>{{ reviewTotal }}</strong>
            <span>篇书评</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'booklists' }" @click="tab = 'booklists'">
            <strong>{{ listTotal }}</strong>
            <span>个书单</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'subscribed' }" @click="tab = 'subscribed'">
            <strong>{{ subTotal }}</strong>
            <span>订阅书单</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'posts' }" @click="tab = 'posts'">
            <strong>{{ postTotal }}</strong>
            <span>篇帖子</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'following' }" @click="tab = 'following'">
            <strong>{{ followingTotal }}</strong>
            <span>关注</span>
          </button>
          <button type="button" class="p-stat" :class="{ active: tab === 'followers' }" @click="tab = 'followers'">
            <strong>{{ followerTotal }}</strong>
            <span>粉丝</span>
          </button>
        </div>
      </div>
    </section>

    <el-tabs v-model="tab" class="tabs" @tab-change="onTabChange">
      <el-tab-pane label="我的书评" name="reviews">
        <div v-loading="reviewLoading" class="card pad">
          <ReviewItem
            v-for="review in myReviews"
            :key="review.id"
            :review="review"
            show-book
            can-manage
            @deleted="loadReviews"
            @updated="loadReviews"
          />
          <el-empty v-if="!myReviews.length && !reviewLoading" description="还没有写过书评">
            <el-button type="primary" round @click="router.push('/books')">去书库写第一篇</el-button>
          </el-empty>
          <div v-if="reviewTotal > reviewSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="reviewTotal"
              :page-size="reviewSize"
              :current-page="reviewPage"
              @current-change="changeReviewPage"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的书单" name="booklists">
        <div v-loading="listLoading" class="card pad">
          <div v-for="list in myLists" :key="list.id" class="row">
            <div class="grow">
              <router-link :to="`/booklists/${list.id}`" class="row-title">{{ list.title }}</router-link>
              <div class="muted tiny">
                {{ list.isPublic === 1 ? '公开' : '私密' }} · {{ list.itemCount }} 本 ·
                {{ list.subscribeCount }} 人订阅
              </div>
            </div>
            <el-button size="small" round plain @click="router.push(`/booklists/${list.id}`)">管理</el-button>
          </div>
          <el-empty v-if="!myLists.length && !listLoading" description="还没有创建书单">
            <el-button type="primary" round @click="router.push('/booklists')">去创建</el-button>
          </el-empty>
          <div v-if="listTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="listTotal"
              :page-size="pageSize"
              :current-page="listPage"
              @current-change="changeListPage"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我订阅的书单" name="subscribed">
        <div v-loading="subLoading" class="card pad">
          <div v-for="list in subscribedLists" :key="list.id" class="row">
            <div class="grow">
              <router-link :to="`/booklists/${list.id}`" class="row-title">{{ list.title }}</router-link>
              <div class="muted tiny">
                by {{ list.nickname }} · {{ list.itemCount }} 本 · {{ list.subscribeCount }} 人订阅
              </div>
            </div>
            <el-button size="small" round plain @click="router.push(`/booklists/${list.id}`)">查看</el-button>
            <el-button size="small" text type="danger" @click="unsubscribe(list.id)">取消订阅</el-button>
          </div>
          <el-empty v-if="!subscribedLists.length && !subLoading" description="还没有订阅公开书单">
            <el-button type="primary" round @click="router.push('/booklists')">去书单广场看看</el-button>
          </el-empty>
          <div v-if="subTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="subTotal"
              :page-size="pageSize"
              :current-page="subPage"
              @current-change="changeSubPage"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的帖子" name="posts">
        <div v-loading="postLoading" class="card pad">
          <div v-for="post in myPosts" :key="post.id" class="row">
            <div class="grow">
              <router-link :to="`/posts/${post.id}`" class="row-title">{{ post.title }}</router-link>
              <div class="muted tiny">
                {{ post.boardName }} · {{ post.replyCount }} 回复 · {{ post.viewCount }} 浏览 ·
                {{ formatDate(post.createTime) }}
              </div>
            </div>
            <el-tag v-if="post.status === 0" size="small" type="info" effect="plain">已隐藏</el-tag>
          </div>
          <el-empty v-if="!myPosts.length && !postLoading" description="还没有发过帖子">
            <el-button type="primary" round @click="router.push('/forum')">去论坛发帖</el-button>
          </el-empty>
          <div v-if="postTotal > pageSize" class="pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :total="postTotal"
              :page-size="pageSize"
              :current-page="postPage"
              @current-change="changePostPage"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的关注" name="following">
        <div v-loading="followingLoading" class="card pad">
          <div v-for="u in followingList" :key="u.id" class="row">
            <router-link :to="`/users/${u.id}`" class="flex grow">
              <el-avatar :size="38" :src="u.avatar || undefined" class="u-avatar">
                {{ firstChar(u.nickname) }}
              </el-avatar>
              <div class="grow">
                <div class="flex wrap">
                  <strong class="user-link">{{ u.nickname }}</strong>
                  <span class="level-pill">Lv.{{ u.level }} {{ u.levelName }}</span>
                </div>
                <div class="muted tiny line-clamp-1">{{ u.bio || '暂无简介' }}</div>
              </div>
            </router-link>
            <el-button size="small" round plain @click="unfollowUser(u)">取消关注</el-button>
          </div>
          <el-empty v-if="!followingList.length && !followingLoading" description="还没有关注任何书友" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的粉丝" name="followers">
        <div v-loading="followerLoading" class="card pad">
          <div v-for="u in followerList" :key="u.id" class="row">
            <router-link :to="`/users/${u.id}`" class="flex grow">
              <el-avatar :size="38" :src="u.avatar || undefined" class="u-avatar">
                {{ firstChar(u.nickname) }}
              </el-avatar>
              <div class="grow">
                <div class="flex wrap">
                  <strong class="user-link">{{ u.nickname }}</strong>
                  <span class="level-pill">Lv.{{ u.level }} {{ u.levelName }}</span>
                </div>
                <div class="muted tiny line-clamp-1">{{ u.bio || '暂无简介' }}</div>
              </div>
            </router-link>
            <el-button
              size="small"
              round
              :type="u.followed ? 'default' : 'primary'"
              plain
              @click="toggleFollowerFollow(u)"
            >
              {{ u.followed ? '已互关' : '回关' }}
            </el-button>
          </div>
          <el-empty v-if="!followerList.length && !followerLoading" description="还没有粉丝" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="积分与等级" name="points">
        <div class="points-layout">
          <section class="card pad">
            <h3 class="sub-head">积分明细</h3>
            <div v-loading="pointLoading">
              <div v-for="log in pointLogs" :key="log.id" class="row">
                <div class="grow">
                  <div class="small">{{ log.remark || log.action }}</div>
                  <div class="muted tiny">{{ formatDate(log.createTime) }} · 余额 {{ log.balance }}</div>
                </div>
                <strong :class="log.delta >= 0 ? 'delta' : 'delta-neg'">
                  {{ log.delta >= 0 ? `+${log.delta}` : log.delta }}
                </strong>
              </div>
              <el-empty v-if="!pointLogs.length && !pointLoading" description="暂无积分变动记录" />
              <div v-if="pointTotal > pageSize" class="pager">
                <el-pagination
                  background
                  layout="prev, pager, next"
                  :total="pointTotal"
                  :page-size="pageSize"
                  :current-page="pointPage"
                  @current-change="(p: number) => { pointPage = p; loadPointLogs() }"
                />
              </div>
            </div>
          </section>

          <aside class="points-side">
            <div class="card pad">
              <h3 class="sub-head">获取规则</h3>
              <div v-for="r in pointActions" :key="r.action" class="rule-row">
                <div>
                  <div class="small">{{ r.name }}</div>
                  <div class="muted tiny">{{ r.limit }}</div>
                </div>
                <span class="delta">+{{ r.points }}</span>
              </div>
            </div>
            <div class="card pad">
              <h3 class="sub-head">等级阶梯</h3>
              <div v-for="lv in levelTiers" :key="lv.level" class="rule-row">
                <span class="level-pill">Lv.{{ lv.level }} {{ lv.levelName }}</span>
                <span class="muted tiny">{{ lv.minPoints }} 积分起</span>
              </div>
              <div v-if="maxUserPoints" class="muted tiny" style="margin-top: 10px">
                说明：普通书友积分上限为 {{ maxUserPoints }} 分，管理员不受上限限制。
              </div>
            </div>
          </aside>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="profileVisible" title="编辑资料" width="460px">
      <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
        <el-form-item label="头像">
          <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
            <div class="flex">
              <el-avatar :size="56" :src="profileForm.avatar || undefined" class="avatar">
                {{ firstChar(profileForm.nickname || store.displayName) }}
              </el-avatar>
              <span class="muted tiny upload-tip">点击更换头像</span>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="profileForm.nickname" maxlength="20" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="profileForm.email" maxlength="100" clearable placeholder="选填，留空可清除" />
        </el-form-item>
        <el-form-item label="个人简介" prop="bio">
          <el-input v-model="profileForm.bio" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="profileVisible = false">取消</el-button>
        <el-button round type="primary" :loading="saving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordVisible" title="修改密码" width="420px">
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input v-model="passwordForm.confirm" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="passwordVisible = false">取消</el-button>
        <el-button round type="primary" :loading="saving" @click="savePassword">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import ReviewItem from '@/components/ReviewItem.vue'
import { changePassword, updateProfile } from '@/api/user'
import { getMyReviews } from '@/api/review'
import { getMyBookLists, getSubscribedBookLists, subscribeBookList } from '@/api/booklist'
import { getMyPosts } from '@/api/forum'
import { getPointLogs, getPointRules } from '@/api/point'
import { getFollowers, getFollowing, toggleFollow } from '@/api/social'
import { uploadImage } from '@/api/admin'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate } from '@/utils/format'
import type { BookList, FollowUser, LevelRule, PointLog, PointRule, Post, Review } from '@/types'

const router = useRouter()
const store = useUserStore()

const tab = ref('reviews')
const pageSize = 10
const myReviews = ref<Review[]>([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewLoading = ref(false)
const reviewSize = 5
const myLists = ref<BookList[]>([])
const listTotal = ref(0)
const listPage = ref(1)
const listLoading = ref(false)
const subscribedLists = ref<BookList[]>([])
const subTotal = ref(0)
const subPage = ref(1)
const subLoading = ref(false)
const myPosts = ref<Post[]>([])
const postTotal = ref(0)
const postPage = ref(1)
const postLoading = ref(false)

const followingList = ref<FollowUser[]>([])
const followingTotal = ref(0)
const followingLoading = ref(false)
const followerList = ref<FollowUser[]>([])
const followerTotal = ref(0)
const followerLoading = ref(false)

const pointLogs = ref<PointLog[]>([])
const pointTotal = ref(0)
const pointPage = ref(1)
const pointLoading = ref(false)
const levelTiers = ref<LevelRule[]>([])
const pointActions = ref<PointRule[]>([])
const maxUserPoints = ref<number | null>(null)

const levelPercent = computed(() => {
  const info = store.userInfo
  if (!info || !info.nextLevelPoints) return 100
  return Math.min(100, Math.round((info.points / info.nextLevelPoints) * 100))
})

const profileVisible = ref(false)
const passwordVisible = ref(false)
const saving = ref(false)
const profileFormRef = ref<FormInstance>()
const profileForm = reactive({ nickname: '', email: '', bio: '', avatar: '' })
const initialProfile = ref({ nickname: '', email: '', bio: '', avatar: '' })
const profileRules: FormRules = {
  nickname: [
    {
      required: true,
      validator: (_rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('昵称不能为空'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  email: [{ type: 'email', message: '请输入合法的邮箱地址', trigger: 'blur' }]
}
const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function loadReviews() {
  reviewLoading.value = true
  try {
    const data = await getMyReviews({ current: reviewPage.value, size: reviewSize })
    myReviews.value = data.records
    reviewTotal.value = data.total
  } finally {
    reviewLoading.value = false
  }
}

function changeReviewPage(page: number) {
  reviewPage.value = page
  loadReviews()
}

async function loadLists() {
  listLoading.value = true
  try {
    const data = await getMyBookLists({ current: listPage.value, size: pageSize })
    myLists.value = data.records
    listTotal.value = data.total
  } finally {
    listLoading.value = false
  }
}

function changeListPage(page: number) {
  listPage.value = page
  loadLists()
}

async function loadSubscribed() {
  subLoading.value = true
  try {
    const data = await getSubscribedBookLists({ current: subPage.value, size: pageSize })
    subscribedLists.value = data.records
    subTotal.value = data.total
  } finally {
    subLoading.value = false
  }
}

function changeSubPage(page: number) {
  subPage.value = page
  loadSubscribed()
}

async function unsubscribe(listId: number) {
  await subscribeBookList(listId)
  ElMessage.success('已取消订阅')
  await loadSubscribed()
}

async function loadPosts() {
  postLoading.value = true
  try {
    const data = await getMyPosts({ current: postPage.value, size: pageSize })
    myPosts.value = data.records
    postTotal.value = data.total
  } finally {
    postLoading.value = false
  }
}

function changePostPage(page: number) {
  postPage.value = page
  loadPosts()
}

async function loadFollowing() {
  if (!store.userInfo) return
  followingLoading.value = true
  try {
    const data = await getFollowing(store.userInfo.id, { current: 1, size: 50 })
    followingList.value = data.records
    followingTotal.value = data.total
  } finally {
    followingLoading.value = false
  }
}

async function loadFollowers() {
  if (!store.userInfo) return
  followerLoading.value = true
  try {
    const data = await getFollowers(store.userInfo.id, { current: 1, size: 50 })
    followerList.value = data.records
    followerTotal.value = data.total
  } finally {
    followerLoading.value = false
  }
}

async function unfollowUser(u: FollowUser) {
  await toggleFollow(u.id)
  ElMessage.success('已取消关注')
  await Promise.all([loadFollowing(), loadFollowers()])
}

async function toggleFollowerFollow(u: FollowUser) {
  const data = await toggleFollow(u.id)
  u.followed = data.followed
  ElMessage.success(data.followed ? '已关注' : '已取消关注')
  await loadFollowing()
}

async function loadPointLogs() {
  pointLoading.value = true
  try {
    const data = await getPointLogs({ current: pointPage.value, size: pageSize })
    pointLogs.value = data.records
    pointTotal.value = data.total
  } finally {
    pointLoading.value = false
  }
}

async function loadRules() {
  if (levelTiers.value.length) return
  const data = await getPointRules()
  levelTiers.value = data.levels
  pointActions.value = data.actions
  maxUserPoints.value = (data as any).maxPoints ?? 3000
}

function onTabChange(name: string | number) {
  if (name === 'points') {
    loadPointLogs()
    loadRules()
  }
}

function openProfile() {
  const nickname = store.userInfo?.nickname || ''
  const email = store.userInfo?.email || ''
  const bio = store.userInfo?.bio || ''
  const avatar = store.userInfo?.avatar || ''
  profileForm.nickname = nickname
  profileForm.email = email
  profileForm.bio = bio
  profileForm.avatar = avatar
  initialProfile.value = {
    nickname: nickname.trim(),
    email: email.trim(),
    bio: bio.trim(),
    avatar: avatar.trim()
  }
  profileVisible.value = true
}

async function uploadAvatar(options: any) {
  const path = await uploadImage(options.file)
  profileForm.avatar = path
  ElMessage.success('头像上传成功')
}

async function saveProfile() {
  if (profileFormRef.value) {
    const valid = await profileFormRef.value.validate().catch(() => false)
    if (!valid) return
  }
  const nickname = profileForm.nickname.trim()
  const email = profileForm.email.trim()
  const bio = profileForm.bio.trim()
  const avatar = profileForm.avatar.trim()
  if (!nickname) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (
    nickname === initialProfile.value.nickname &&
    email === initialProfile.value.email &&
    bio === initialProfile.value.bio &&
    avatar === initialProfile.value.avatar
  ) {
    ElMessage.info('资料未发生变化')
    return
  }
  saving.value = true
  try {
    await updateProfile({
      nickname,
      email,
      bio,
      avatar
    })
    await store.fetchMe()
    ElMessage.success('资料已更新')
    profileVisible.value = false
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  if (!passwordFormRef.value) return
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await changePassword({ oldPassword: passwordForm.oldPassword, newPassword: passwordForm.newPassword })
    ElMessage.success('密码已修改，请重新登录')
    passwordVisible.value = false
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirm = ''
    store.clear()
    router.push('/login')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await store.fetchMe().catch(() => {})
  loadReviews()
  loadLists()
  loadSubscribed()
  loadPosts()
  loadFollowing()
  loadFollowers()
})
</script>

<style scoped>
.profile-card {
  overflow: hidden;
  margin-bottom: 24px;
}

.profile-banner {
  height: 76px;
  background: linear-gradient(125deg, #215447 0%, #387565 55%, #b8833e33 100%);
}

.profile-body {
  padding: 0 28px 22px;
}

.profile-main {
  display: flex;
  align-items: flex-end;
  gap: 20px;
  margin-top: -36px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.avatar {
  background: var(--primary);
  color: #fff;
  font-size: 28px;
  border: 4px solid var(--card);
  box-shadow: var(--shadow-sm);
  flex-shrink: 0;
}

.name {
  font-size: 26px;
  margin-right: 4px;
}

.points-pill {
  font-size: 11.5px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  color: var(--ink-soft);
  font-weight: 600;
}

.level-progress {
  max-width: 280px;
  margin-top: 8px;
}

.bio {
  margin: 6px 0 4px;
  max-width: 560px;
}

.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.profile-stats {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
}

.p-stat {
  border: 1px solid var(--line);
  background: var(--paper-soft);
  border-radius: 10px;
  padding: 10px 12px;
  display: flex;
  align-items: baseline;
  gap: 5px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.p-stat strong {
  font-family: var(--font-serif);
  font-size: 19px;
  color: var(--primary-deep);
}

.p-stat span {
  font-size: 12px;
  color: var(--muted);
}

.p-stat:hover,
.p-stat.active {
  background: var(--primary-soft);
  border-color: rgba(36, 92, 79, 0.35);
}

.tabs {
  margin-bottom: 8px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

.row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 8px;
  margin: 0 -8px;
  border-radius: 10px;
  border-bottom: 1px dashed var(--line);
  transition: background 0.16s ease;
}

.row:hover {
  background: var(--paper-soft);
}

.row:last-child {
  border-bottom: none;
}

.row-title {
  font-family: var(--font-serif);
  font-size: 15.5px;
  font-weight: 600;
  color: var(--ink);
}

.row-title:hover {
  color: var(--primary);
}

.u-avatar {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
  flex-shrink: 0;
}

.points-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 310px;
  gap: 18px;
  align-items: start;
}

.points-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sub-head {
  font-size: 16px;
  margin-bottom: 12px;
}

.rule-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px dashed var(--line);
}

.rule-row:last-child {
  border-bottom: none;
}

.delta {
  color: var(--primary);
  font-weight: 600;
}

.delta-neg {
  color: var(--danger);
  font-weight: 600;
}

.upload-tip {
  margin-left: 10px;
}

@media (max-width: 900px) {
  .profile-stats {
    grid-template-columns: repeat(3, 1fr);
  }
  .points-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .profile-stats {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
