<template>
  <div>
    <div class="card pad toolbar">
      <el-radio-group v-model="statusFilter" @change="reload">
        <el-radio-button :value="0">待处理</el-radio-button>
        <el-radio-button :value="1">已处理</el-radio-button>
        <el-radio-button :value="2">已驳回</el-radio-button>
        <el-radio-button :value="undefined">全部</el-radio-button>
      </el-radio-group>
      <el-select v-model="typeFilter" placeholder="全部类型" clearable class="sel" @change="reload">
        <el-option label="书评" value="review" />
        <el-option label="帖子" value="post" />
        <el-option label="书单" value="book_list" />
      </el-select>
      <el-button @click="reload">刷新</el-button>
    </div>

    <div class="admin-table-card">
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column label="举报对象" min-width="230">
          <template #default="{ row }">
            <div class="flex">
              <el-tag size="small" effect="plain">{{ row.targetTypeName }}</el-tag>
              <span class="target line-clamp-1">{{ row.targetTitle }}</span>
            </div>
            <div class="muted tiny">作者：{{ row.targetOwnerName || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="举报理由" min-width="200">
          <template #default="{ row }">
            <span class="reason">{{ row.reason }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="reporterName" label="举报人" width="110" />
        <el-table-column label="举报时间" width="165">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type as any" size="small" effect="plain">
              {{ statusOf(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理结果" min-width="150">
          <template #default="{ row }">
            <span class="muted tiny">{{ row.handleResult || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text @click="openDetail(row)">查看</el-button>
            <el-button v-if="row.status === 0" size="small" type="primary" @click="openHandle(row)">
              处理
            </el-button>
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

    <el-dialog v-model="detailVisible" title="举报完整详情" width="600px">
      <div v-if="detailItem" class="detail-box">
        <div class="detail-meta">
          <el-tag size="small" effect="plain">{{ detailItem.targetTypeName }}</el-tag>
          <span>作者：<strong>{{ detailItem.targetOwnerName || '—' }}</strong></span>
          <span>举报人：<strong>{{ detailItem.reporterName }}</strong></span>
          <el-tag :type="statusOf(detailItem.status).type as any" size="small" effect="plain">
            {{ statusOf(detailItem.status).label }}
          </el-tag>
        </div>

        <div class="detail-block">
          <div class="detail-label">举报对象标题 / 摘要</div>
          <div class="detail-text">{{ detailItem.targetTitle || '—' }}</div>
        </div>

        <div class="detail-block">
          <div class="detail-label">完整被举报内容</div>
          <div class="detail-scroll">{{ detailItem.targetContent || detailItem.targetTitle || '（内容已删除或为空）' }}</div>
        </div>

        <div class="detail-block">
          <div class="detail-label">完整举报理由</div>
          <div class="detail-scroll compact">{{ detailItem.reason }}</div>
        </div>

        <div v-if="detailItem.handleResult" class="detail-block">
          <div class="detail-label">处理结果</div>
          <div class="detail-text">{{ detailItem.handleResult }}</div>
        </div>
      </div>
      <template #footer>
        <el-button v-if="targetJumpPath(detailItem)" plain @click="jumpToTarget(detailItem!)">
          查看原页面
        </el-button>
        <el-button v-if="detailItem?.status === 0" type="primary" @click="switchToHandle">
          立即处理
        </el-button>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handleVisible" title="处理举报" width="560px">
      <div v-if="handling" class="handle-info">
        <div class="detail-meta">
          <el-tag size="small" effect="plain">{{ handling.targetTypeName }}</el-tag>
          <span class="muted small">作者：{{ handling.targetOwnerName || '—' }}</span>
          <span class="muted small">举报人：{{ handling.reporterName }}</span>
        </div>
        <div class="detail-block">
          <div class="detail-label">完整被举报内容</div>
          <div class="detail-scroll">{{ handling.targetContent || handling.targetTitle || '（内容已删除或为空）' }}</div>
        </div>
        <div class="detail-block">
          <div class="detail-label">举报理由</div>
          <div class="detail-scroll compact">{{ handling.reason }}</div>
        </div>
      </div>
      <el-form label-position="top">
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.status">
            <el-radio :value="1">举报成立</el-radio>
            <el-radio :value="2">驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>
        <template v-if="handleForm.status === 1">
          <el-form-item label="下架违规内容">
            <el-switch v-model="handleForm.deleteContent" />
            <span class="muted tiny delete-tip">默认开启：成立后将删除该{{ handling?.targetTypeName }}</span>
          </el-form-item>
          <el-form-item label="扣除被举报人积分">
            <el-input-number v-model="handleForm.deductPoints" :min="0" :max="100" :step="5" />
            <span class="muted tiny delete-tip">默认扣 10 分，0 表示不扣分，最低保底 0 分</span>
          </el-form-item>
        </template>
        <el-form-item label="处理说明">
          <el-input
            v-model="handleForm.handleResult"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="选填；留空将自动生成处置结果说明"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAdminReports, handleReport } from '@/api/admin'
import { formatDate, reportStatus } from '@/utils/format'
import type { ReportItem } from '@/types'

const router = useRouter()
const records = ref<ReportItem[]>([])
const total = ref(0)
const current = ref(1)
const size = 10
const statusFilter = ref<number | undefined>(0)
const typeFilter = ref<string | undefined>(undefined)
const loading = ref(false)

const detailVisible = ref(false)
const detailItem = ref<ReportItem | null>(null)
const handleVisible = ref(false)
const handling = ref<ReportItem | null>(null)
const saving = ref(false)
const handleForm = reactive({ status: 1, handleResult: '', deleteContent: true, deductPoints: 10 })

function statusOf(status: number) {
  return reportStatus[status] || { label: '未知', type: 'info' }
}

function targetJumpPath(item: ReportItem | null) {
  if (!item) return ''
  if (item.targetType === 'post') return `/posts/${item.targetId}`
  if (item.targetType === 'book_list') return `/booklists/${item.targetId}`
  if (item.targetType === 'review' && item.targetBookId) return `/books/${item.targetBookId}#reviews`
  return ''
}

function jumpToTarget(item: ReportItem) {
  const path = targetJumpPath(item)
  if (!path) return
  detailVisible.value = false
  router.push(path)
}

function openDetail(row: ReportItem) {
  detailItem.value = row
  detailVisible.value = true
}

function switchToHandle() {
  if (!detailItem.value) return
  const row = detailItem.value
  detailVisible.value = false
  openHandle(row)
}

async function load() {
  loading.value = true
  try {
    const data = await getAdminReports({
      status: statusFilter.value,
      targetType: typeFilter.value,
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

function openHandle(row: ReportItem) {
  handling.value = row
  handleForm.status = 1
  handleForm.handleResult = ''
  handleForm.deleteContent = true
  handleForm.deductPoints = 10
  handleVisible.value = true
}

async function submitHandle() {
  if (!handling.value) return
  saving.value = true
  try {
    await handleReport(handling.value.id, {
      status: handleForm.status,
      handleResult: handleForm.handleResult || undefined,
      deleteContent: handleForm.status === 1 && handleForm.deleteContent,
      deductPoints: handleForm.status === 1 ? handleForm.deductPoints : 0
    })
    ElMessage.success('处理完成')
    handleVisible.value = false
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

.sel {
  width: 140px;
}

.target {
  font-size: 14px;
  max-width: 260px;
}

.reason {
  font-size: 13px;
  color: #5c5544;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.handle-info {
  margin-bottom: 14px;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  font-size: 13px;
}

.detail-block {
  margin-bottom: 12px;
}

.detail-label {
  font-size: 12px;
  color: var(--muted);
  margin-bottom: 4px;
  font-weight: 600;
}

.detail-text {
  font-size: 13.5px;
  color: var(--ink);
  word-break: break-word;
  overflow-wrap: anywhere;
}

.detail-scroll {
  max-height: 220px;
  overflow-y: auto;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--ink-soft);
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.detail-scroll.compact {
  max-height: 110px;
}

.delete-tip {
  margin-left: 8px;
}
</style>
