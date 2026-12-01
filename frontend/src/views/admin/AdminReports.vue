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
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" size="small" type="primary" @click="openHandle(row)">
              处理
            </el-button>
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

    <el-dialog v-model="handleVisible" title="处理举报" width="460px">
      <div v-if="handling" class="handle-info">
        <p class="muted small">
          {{ handling.targetTypeName }}：<strong>{{ handling.targetTitle }}</strong>
        </p>
        <p class="muted small">举报理由：{{ handling.reason }}</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.status">
            <el-radio :value="1">举报成立</el-radio>
            <el-radio :value="2">驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input
            v-model="handleForm.handleResult"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="记录处理说明，便于追溯"
          />
        </el-form-item>
        <el-form-item v-if="handleForm.status === 1" label="同时下架被举报内容">
          <el-switch v-model="handleForm.deleteContent" />
          <span class="muted tiny delete-tip">开启后将删除该{{ handling?.targetTypeName }}</span>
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
import { ElMessage } from 'element-plus'
import { getAdminReports, handleReport } from '@/api/admin'
import { formatDate, reportStatus } from '@/utils/format'
import type { ReportItem } from '@/types'

const records = ref<ReportItem[]>([])
const total = ref(0)
const current = ref(1)
const size = 10
const statusFilter = ref<number | undefined>(0)
const typeFilter = ref<string | undefined>(undefined)
const loading = ref(false)

const handleVisible = ref(false)
const handling = ref<ReportItem | null>(null)
const saving = ref(false)
const handleForm = reactive({ status: 1, handleResult: '', deleteContent: false })

function statusOf(status: number) {
  return reportStatus[status] || { label: '未知', type: 'info' }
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
  handleForm.deleteContent = false
  handleVisible.value = true
}

async function submitHandle() {
  if (!handling.value) return
  saving.value = true
  try {
    await handleReport(handling.value.id, {
      status: handleForm.status,
      handleResult: handleForm.handleResult || undefined,
      deleteContent: handleForm.status === 1 && handleForm.deleteContent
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

.handle-info p {
  margin: 0 0 8px;
}

.delete-tip {
  margin-left: 8px;
}
</style>
