<template>
  <div>
    <div class="card pad toolbar">
      <el-select v-model="moduleFilter" placeholder="全部模块" clearable class="sel" @change="reload">
        <el-option label="书籍 (book)" value="book" />
        <el-option label="分类 (category)" value="category" />
        <el-option label="推荐审核 (recommend)" value="recommend" />
        <el-option label="举报处理 (report)" value="report" />
        <el-option label="内容治理 (content)" value="content" />
        <el-option label="用户管理 (user)" value="user" />
        <el-option label="板块配置 (board)" value="board" />
        <el-option label="公告轮播 (notice)" value="notice" />
      </el-select>
      <el-select
        v-model="adminIdFilter"
        placeholder="全部操作账号"
        clearable
        filterable
        class="sel-account"
        @change="reload"
      >
        <el-option
          v-for="op in operators"
          :key="op.id"
          :label="`${op.nickname} (@${op.username})`"
          :value="op.id"
        />
      </el-select>
      <el-input
        v-model="accountFilter"
        placeholder="按账号 / 昵称过滤"
        clearable
        class="kw-sm"
        @keyup.enter="reload"
      />
      <el-input
        v-model="keyword"
        placeholder="搜索动作或详情…"
        clearable
        class="kw"
        @keyup.enter="reload"
      />
      <el-button type="primary" @click="reload">查询</el-button>
    </div>

    <div class="admin-table-card">
      <el-table v-loading="loading" :data="logs" stripe>
        <el-table-column label="时间" width="165">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作人" width="160">
          <template #default="{ row }">
            <div>{{ row.adminNickname }}</div>
            <button type="button" class="account-chip" @click="filterByOperator(row.adminId)">
              @{{ row.adminUsername }}
            </button>
          </template>
        </el-table-column>
        <el-table-column label="模块" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ moduleName[row.module] || row.module }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="动作" width="150" />
        <el-table-column label="目标" width="130">
          <template #default="{ row }">
            <span v-if="row.targetType" class="muted tiny">
              {{ row.targetType }} #{{ row.targetId }}
            </span>
            <span v-else class="muted tiny">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="detail" label="详情" min-width="220" show-overflow-tooltip />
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
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getLogAdmins, getOperationLogs } from '@/api/admin'
import { formatDate } from '@/utils/format'
import type { AdminOperator, OperationLog } from '@/types'

const logs = ref<OperationLog[]>([])
const operators = ref<AdminOperator[]>([])
const moduleFilter = ref<string | undefined>(undefined)
const adminIdFilter = ref<number | undefined>(undefined)
const accountFilter = ref('')
const keyword = ref('')
const current = ref(1)
const size = 15
const total = ref(0)
const loading = ref(false)

const moduleName: Record<string, string> = {
  book: '书籍',
  category: '分类',
  recommend: '推荐审核',
  report: '举报处理',
  content: '内容治理',
  user: '用户管理',
  board: '板块配置',
  notice: '公告轮播'
}

async function load() {
  loading.value = true
  try {
    const data = await getOperationLogs({
      module: moduleFilter.value || undefined,
      adminId: adminIdFilter.value || undefined,
      adminAccount: accountFilter.value || undefined,
      keyword: keyword.value || undefined,
      current: current.value,
      size
    })
    logs.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function filterByOperator(adminId: number) {
  adminIdFilter.value = adminId
  reload()
}

function reload() {
  current.value = 1
  load()
}

function changePage(page: number) {
  current.value = page
  load()
}

onMounted(async () => {
  getLogAdmins()
    .then((data) => {
      operators.value = data
    })
    .catch(() => {})
  await load()
})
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
  width: 170px;
}

.sel-account {
  width: 210px;
}

.kw-sm {
  width: 170px;
}

.kw {
  width: 220px;
}

.account-chip {
  border: none;
  background: transparent;
  padding: 0;
  color: var(--primary);
  font-size: 12px;
  cursor: pointer;
}

.account-chip:hover {
  text-decoration: underline;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

@media (max-width: 720px) {
  .kw {
    width: 100%;
  }
}
</style>
