<template>
  <div>
    <div class="card pad toolbar">
      <el-radio-group v-model="statusFilter" @change="reload">
        <el-radio-button :value="0">待审核</el-radio-button>
        <el-radio-button :value="1">已通过</el-radio-button>
        <el-radio-button :value="2">已驳回</el-radio-button>
        <el-radio-button :value="undefined">全部</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="keyword"
        placeholder="搜索书名 / 作者"
        clearable
        class="kw"
        @keyup.enter="reload"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button @click="reload">查询</el-button>
    </div>

    <div class="admin-table-card">
      <el-table v-loading="loading" :data="records" stripe row-key="id">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="expand">
              <p><strong>简介：</strong>{{ row.intro || '（未填写）' }}</p>
              <p>
                <strong>来源链接：</strong>
                <a v-if="isSafeHttpUrl(row.sourceUrl)" :href="row.sourceUrl" target="_blank" rel="noopener noreferrer">
                  {{ row.sourceUrl }}
                </a>
                <span v-else-if="row.sourceUrl" class="muted">{{ row.sourceUrl }}（链接协议受限）</span>
                <span v-else class="muted">（未填写）</span>
              </p>
              <p v-if="row.rejectReason"><strong>驳回理由：</strong>{{ row.rejectReason }}</p>
              <p v-if="row.status === 1 && row.bookId">
                <strong>已生成书籍：</strong>
                <router-link :to="`/books/${row.bookId}`" class="link">书籍 #{{ row.bookId }} →</router-link>
              </p>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="书籍信息" min-width="200">
          <template #default="{ row }">
            <div class="title">{{ row.title }}</div>
            <div class="muted tiny">{{ row.author }} · {{ row.categoryName || '未分类' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="nickname" label="推荐人" width="130" />
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type as any" size="small" effect="plain">
              {{ statusOf(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 0">
              <el-button size="small" type="primary" @click="approve(row)">通过</el-button>
              <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
            </template>
            <span v-else class="muted tiny">已处理</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="pager">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="size"
        :current-page="current"
        @current-change="changePage"
      />
    </div>

    <el-dialog v-model="rejectVisible" title="驳回推荐" width="440px">
      <p class="muted small">
        书籍：<strong>{{ rejecting?.title }}</strong> / {{ rejecting?.author }}
      </p>
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="4"
        maxlength="255"
        show-word-limit
        placeholder="请说明驳回理由，书友会看到这条说明"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { approveRecommend, getAdminRecommends, rejectRecommend } from '@/api/admin'
import { formatDate, isSafeHttpUrl, recommendStatus } from '@/utils/format'
import type { Recommend } from '@/types'

const records = ref<Recommend[]>([])
const total = ref(0)
const current = ref(1)
const size = 10
const keyword = ref('')
const statusFilter = ref<number | undefined>(0)
const loading = ref(false)

const rejectVisible = ref(false)
const rejecting = ref<Recommend | null>(null)
const rejectReason = ref('')
const saving = ref(false)

function statusOf(status: number) {
  return recommendStatus[status] || { label: '未知', type: 'info' }
}

async function load() {
  loading.value = true
  try {
    const data = await getAdminRecommends({
      status: statusFilter.value,
      keyword: keyword.value || undefined,
      current: current.value,
      size
    })
    records.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  current.value = 1
  load()
}

function changePage(page: number) {
  current.value = page
  load()
}

async function approve(row: Recommend) {
  await ElMessageBox.confirm(
    `通过后将在书库生成《${row.title}》的正式条目，确定通过吗？`,
    '通过推荐',
    { type: 'success' }
  )
  const data = await approveRecommend(row.id)
  ElMessage.success(`已通过，生成书籍 #${data.bookId}`)
  await load()
}

function openReject(row: Recommend) {
  rejecting.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  if (!rejecting.value) return
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请填写驳回理由')
    return
  }
  saving.value = true
  try {
    await rejectRecommend(rejecting.value.id, rejectReason.value.trim())
    ElMessage.success('已驳回')
    rejectVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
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
  width: 230px;
  margin-left: auto;
}

.title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 14px;
}

.expand {
  padding: 6px 26px 10px;
  font-size: 13px;
  color: #4a4538;
}

.expand p {
  margin: 6px 0;
}

.link {
  color: var(--primary);
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
