<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>书单广场</h1>
        <p class="muted small">书友整理的主题书单，找到你的下一本</p>
      </div>
      <el-button type="primary" round @click="openCreate">
        <el-icon><Plus /></el-icon>
        创建书单
      </el-button>
    </div>

    <div class="card pad toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索书单名称或简介"
        clearable
        class="kw"
        @keyup.enter="apply"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-radio-group v-model="sortBy" @change="apply">
        <el-radio-button value="new">最新</el-radio-button>
        <el-radio-button value="hot">最热</el-radio-button>
      </el-radio-group>
      <el-button type="primary" @click="apply">搜索</el-button>
    </div>

    <div v-loading="loading" class="list-grid">
      <div v-for="list in lists" :key="list.id" class="list-card card">
        <div class="list-head">
          <div class="flex-between">
            <router-link :to="`/booklists/${list.id}`" class="list-title">{{ list.title }}</router-link>
            <el-tag v-if="list.isPublic === 0" size="small" type="info" effect="plain">私密</el-tag>
          </div>
          <p class="muted small line-clamp-2">{{ list.description || '这个书单还没有简介' }}</p>
        </div>
        <div class="list-foot">
          <div class="flex">
            <el-avatar :size="24" :src="list.avatar || undefined">{{ firstChar(list.nickname) }}</el-avatar>
            <span class="muted tiny">{{ list.nickname }}</span>
          </div>
          <div class="flex">
            <span class="muted tiny">{{ list.itemCount }} 本</span>
            <el-button
              v-if="!isMine(list)"
              size="small"
              :type="list.subscribed ? 'default' : 'primary'"
              plain
              @click="toggleSubscribe(list)"
            >
              {{ list.subscribed ? '已订阅' : '订阅' }}
            </el-button>
            <el-tag v-else size="small" effect="plain">我的</el-tag>
          </div>
        </div>
      </div>
    </div>

    <el-empty v-if="!lists.length && !loading" description="还没有公开书单，创建第一个吧" />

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

    <el-dialog v-model="createVisible" title="创建书单" width="440px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="书单名称" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="例如：硬核科幻入门" />
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="介绍一下这个书单的主题"
          />
        </el-form-item>
        <el-form-item label="可见性">
          <el-switch v-model="form.publicList" active-text="公开" inactive-text="私密" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createBookList, getBookLists, subscribeBookList } from '@/api/booklist'
import { useUserStore } from '@/stores/user'
import { firstChar } from '@/utils/format'
import type { BookList } from '@/types'

const router = useRouter()
const store = useUserStore()

const lists = ref<BookList[]>([])
const total = ref(0)
const current = ref(1)
const size = 9
const keyword = ref('')
const sortBy = ref('new')
const loading = ref(false)

const createVisible = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ title: '', description: '', publicList: true })
const rules: FormRules = {
  title: [{ required: true, message: '请输入书单名称', trigger: 'blur' }]
}

function isMine(list: BookList) {
  return list.userId === store.userInfo?.id
}

async function load() {
  loading.value = true
  try {
    const data = await getBookLists({
      keyword: keyword.value || undefined,
      sortBy: sortBy.value,
      current: current.value,
      size
    })
    lists.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function apply() {
  current.value = 1
  load()
}

function changePage(page: number) {
  current.value = page
  load()
}

function openCreate() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: '/booklists' } })
    return
  }
  form.title = ''
  form.description = ''
  form.publicList = true
  createVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const id = await createBookList({
      title: form.title,
      description: form.description || undefined,
      isPublic: form.publicList ? 1 : 0
    })
    ElMessage.success('书单已创建')
    createVisible.value = false
    router.push(`/booklists/${id}`)
  } finally {
    submitting.value = false
  }
}

async function toggleSubscribe(list: BookList) {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: '/booklists' } })
    return
  }
  const data = await subscribeBookList(list.id)
  list.subscribed = data.subscribed
  list.subscribeCount = data.subscribeCount
  ElMessage.success(data.subscribed ? '订阅成功' : '已取消订阅')
}

onMounted(load)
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

.toolbar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.kw {
  width: 280px;
}

.list-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 18px;
  min-height: 160px;
}

.list-card {
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.list-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}

.list-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 17px;
}

.list-head p {
  margin: 8px 0 0;
  min-height: 44px;
}

.list-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px dashed var(--line);
  padding-top: 12px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 26px;
}

@media (max-width: 720px) {
  .kw {
    width: 100%;
  }
}
</style>
