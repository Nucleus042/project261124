<template>
  <div class="page">
    <header class="page-hero">
      <div>
        <span class="page-hero-kicker">RECOMMEND A BOOK</span>
        <h1>推荐书籍</h1>
        <p class="page-hero-sub">把书库里还没有的好书推荐给平台，管理员审核通过后即可正式上架</p>
      </div>
      <el-button round plain @click="scrollToMine">我的推荐 ↓</el-button>
    </header>

    <div class="layout">
      <section class="card pad form-card">
        <div class="flex-between form-top">
          <h3 class="card-title">填写书籍信息</h3>
          <el-button size="small" round plain :loading="checking" @click="checkDuplicate">去重检测</el-button>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="form">
          <div class="grid-2">
            <el-form-item label="书名" prop="title">
              <el-input v-model="form.title" maxlength="150" placeholder="例如：球状闪电" @blur="checkDuplicate" />
            </el-form-item>
            <el-form-item label="作者" prop="author">
              <el-input v-model="form.author" maxlength="100" placeholder="例如：刘慈欣" @blur="checkDuplicate" />
            </el-form-item>
          </div>

          <div class="grid-2">
            <el-form-item label="分类" prop="categoryId">
              <el-tree-select
                v-model="form.categoryId"
                :data="categoryTree"
                :props="{ label: 'name', value: 'id', children: 'children' }"
                check-strictly
                clearable
                placeholder="选择分类"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="封面（选填）">
              <el-upload
                :show-file-list="false"
                :http-request="uploadCover"
                accept="image/*"
                class="cover-uploader"
              >
                <div class="cover-box">
                  <img v-if="form.cover" :src="form.cover" alt="cover" />
                  <div v-else class="cover-placeholder">
                    <el-icon><Plus /></el-icon>
                    <span class="tiny">上传封面</span>
                  </div>
                </div>
              </el-upload>
            </el-form-item>
          </div>

          <el-form-item label="简介" prop="intro">
            <el-input
              v-model="form.intro"
              type="textarea"
              :rows="4"
              maxlength="5000"
              show-word-limit
              placeholder="不用剧透，说说这本书讲了什么、为什么值得读"
            />
          </el-form-item>

          <el-form-item label="来源链接" prop="sourceUrl">
            <el-input v-model="form.sourceUrl" maxlength="500" placeholder="如豆瓣读书页面链接，仅作跳转" />
          </el-form-item>

          <el-alert
            v-if="duplicate"
            :type="duplicate.type as any"
            :title="duplicate.title"
            show-icon
            :closable="false"
            class="dup-tip"
          >
            <template #default>
              <span>{{ duplicate.description }}</span>
              <router-link v-if="duplicate.bookId" :to="`/books/${duplicate.bookId}`" class="link">
                前往书籍详情 →
              </router-link>
            </template>
          </el-alert>

          <el-button type="primary" round class="submit" :loading="submitting" @click="submit">
            提交推荐
          </el-button>
          <p class="muted tiny submit-note">
            提示：平台只收录书籍元数据与外链，不提交、不存储小说正文。
          </p>
        </el-form>
      </section>

      <aside class="side">
        <div class="card pad preview-card">
          <span class="preview-label">实时封面预览</span>
          <div class="preview-stage">
            <BookCover
              :book="{
                title: form.title || '待荐书目',
                author: form.author || '作者名',
                cover: form.cover
              }"
              width="126px"
              radius="10px"
            />
          </div>
          <div class="preview-meta">
            <strong class="line-clamp-1">{{ form.title || '待荐书目' }}</strong>
            <span class="muted tiny">{{ form.author || '作者名' }}</span>
          </div>
        </div>

        <div class="card pad">
          <h3 class="card-title">审核流程</h3>
          <ol class="steps">
            <li><strong>提交信息</strong><span>书名、作者、简介、来源链接</span></li>
            <li><strong>系统去重</strong><span>按「书名 + 作者」检测书库</span></li>
            <li><strong>管理员审核</strong><span>通过则生成书籍条目</span></li>
            <li><strong>查看结果</strong><span>驳回时会给出理由</span></li>
          </ol>
        </div>

        <div class="card pad tip-card">
          <h3 class="card-title">推荐小贴士</h3>
          <p class="muted small">
            填写真实的来源链接能显著提高审核通过率；简介请用自己的话写，避免直接复制他人书评。
          </p>
        </div>
      </aside>
    </div>

    <section id="my-recommends" class="section">
      <div class="section-head">
        <div>
          <span class="section-kicker">SUBMISSIONS</span>
          <h2 class="section-title">我的推荐</h2>
        </div>
        <span class="muted small">共 {{ total }} 条</span>
      </div>

      <div v-loading="loading" class="card pad">
        <div v-for="item in recommends" :key="item.id" class="rec-row">
          <div class="grow">
            <div class="flex wrap">
              <strong class="rec-title">{{ item.title }}</strong>
              <span class="muted small">{{ item.author }}</span>
              <el-tag :type="statusOf(item.status).type as any" size="small" effect="plain">
                {{ statusOf(item.status).label }}
              </el-tag>
            </div>
            <div class="muted tiny">
              {{ item.categoryName || '未分类' }} · 提交于 {{ formatDate(item.createTime) }}
            </div>
            <p v-if="item.rejectReason" class="reject">
              驳回理由：{{ item.rejectReason }}
            </p>
            <router-link
              v-if="item.status === 1 && item.bookId"
              :to="`/books/${item.bookId}`"
              class="small link"
            >
              查看已上架书籍 →
            </router-link>
          </div>
          <el-button v-if="item.status === 0" size="small" text @click="withdrawTip">等待审核中</el-button>
        </div>

        <el-empty v-if="!recommends.length && !loading" description="还没有提交过推荐" />
      </div>

      <div v-if="total > size" class="pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="current"
          @current-change="changePage"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import { checkRecommend, getMyRecommends, submitRecommend } from '@/api/recommend'
import { getCategoryTree } from '@/api/book'
import { uploadImage } from '@/api/admin'
import { formatDate, recommendStatus } from '@/utils/format'
import type { CategoryTree, Recommend } from '@/types'

const formRef = ref<FormInstance>()
const submitting = ref(false)
const checking = ref(false)
const loading = ref(false)
const categoryTree = ref<CategoryTree[]>([])
const duplicate = ref<{ type: string; title: string; description: string; bookId?: number } | null>(null)

const form = reactive({
  title: '',
  author: '',
  categoryId: undefined as number | undefined,
  intro: '',
  sourceUrl: '',
  cover: ''
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  sourceUrl: [
    {
      validator: (_rule, value, cb) => {
        if (!value || !String(value).trim()) return cb()
        if (!/^https?:\/\/\S+/i.test(String(value).trim())) {
          return cb(new Error('来源链接必须以 http:// 或 https:// 开头'))
        }
        cb()
      },
      trigger: 'blur'
    }
  ]
}

const recommends = ref<Recommend[]>([])
const total = ref(0)
const current = ref(1)
const size = 6

function statusOf(status: number) {
  return recommendStatus[status] || { label: '未知', type: 'info' }
}

async function checkDuplicate() {
  if (!form.title.trim() || !form.author.trim()) return
  checking.value = true
  try {
    const data = await checkRecommend({ title: form.title.trim(), author: form.author.trim() })
    if (data.exists) {
      duplicate.value = {
        type: 'warning',
        title: `书库中已有《${data.bookTitle}》`,
        description: '无需重复推荐，可以直接去书籍详情页写书评。',
        bookId: data.bookId
      }
    } else if (data.pending) {
      duplicate.value = {
        type: 'info',
        title: '该书正在审核中',
        description: data.message || '已有书友提交过这本书，请耐心等待审核结果。'
      }
    } else {
      duplicate.value = null
    }
  } finally {
    checking.value = false
  }
}

async function uploadCover(options: any) {
  const path = await uploadImage(options.file)
  form.cover = path
  ElMessage.success('封面上传成功')
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await submitRecommend({
      title: form.title,
      author: form.author,
      categoryId: form.categoryId ?? null,
      intro: form.intro || undefined,
      sourceUrl: form.sourceUrl || undefined,
      cover: form.cover || undefined
    })
    ElMessage.success('推荐已提交，请等待管理员审核')
    form.title = ''
    form.author = ''
    form.intro = ''
    form.sourceUrl = ''
    form.cover = ''
    form.categoryId = undefined
    duplicate.value = null
    current.value = 1
    await loadRecommends()
  } finally {
    submitting.value = false
  }
}

function withdrawTip() {
  ElMessage.info('审核由管理员处理，请耐心等待')
}

async function loadRecommends() {
  loading.value = true
  try {
    const data = await getMyRecommends({ current: current.value, size })
    recommends.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function changePage(page: number) {
  current.value = page
  loadRecommends()
}

function scrollToMine() {
  document.getElementById('my-recommends')?.scrollIntoView({ behavior: 'smooth' })
}

onMounted(async () => {
  categoryTree.value = await getCategoryTree()
  await loadRecommends()
})
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 310px;
  gap: 22px;
  align-items: start;
  margin-bottom: 42px;
}

.form-top {
  margin-bottom: 14px;
}

.card-title {
  font-size: 17px;
  margin: 0;
}

.form {
  display: flex;
  flex-direction: column;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.cover-uploader :deep(.el-upload) {
  border: none;
}

.cover-box {
  width: 92px;
  height: 128px;
  border-radius: 10px;
  overflow: hidden;
  border: 1.5px dashed var(--line-strong);
  display: grid;
  place-items: center;
  background: var(--paper-soft);
  cursor: pointer;
  transition: border-color 0.16s ease;
}

.cover-box:hover {
  border-color: var(--primary);
}

.cover-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: var(--muted);
}

.dup-tip {
  margin-bottom: 14px;
}

.submit {
  align-self: flex-start;
  margin-top: 4px;
}

.submit-note {
  margin: 10px 0 0;
}

.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.preview-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  background: linear-gradient(160deg, var(--card), var(--paper-soft));
}

.preview-label {
  font-size: 11px;
  letter-spacing: 0.14em;
  color: var(--muted);
  margin-bottom: 12px;
}

.preview-stage {
  margin-bottom: 12px;
}

.preview-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  width: 100%;
}

.preview-meta strong {
  font-family: var(--font-serif);
  font-size: 15px;
}

.steps {
  margin: 14px 0 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  font-size: 13px;
}

.steps li {
  color: var(--muted);
}

.steps strong {
  display: block;
  color: var(--ink);
  font-size: 13.5px;
}

.steps span {
  font-size: 12px;
}

.tip-card {
  background: linear-gradient(145deg, var(--card), var(--primary-soft));
}

.tip-card p {
  margin: 10px 0 0;
  line-height: 1.75;
}

.rec-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 15px 0;
  border-bottom: 1px dashed var(--line);
}

.rec-row:last-child {
  border-bottom: none;
}

.rec-title {
  font-family: var(--font-serif);
  font-size: 15.5px;
}

.reject {
  color: var(--danger);
  font-size: 12.5px;
  background: var(--seal-soft);
  padding: 5px 10px;
  border-radius: 8px;
  margin: 8px 0 0;
  width: fit-content;
}

.link {
  display: inline-block;
  margin-top: 6px;
  color: var(--primary);
  font-weight: 500;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
