<template>
  <div>
    <div class="card pad toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索用户名 / 昵称 / 邮箱"
        clearable
        class="kw"
        @keyup.enter="reload"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button @click="reload">查询</el-button>
      <span class="muted tiny">共 {{ total }} 位用户</span>
    </div>

    <div class="admin-table-card">
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="flex">
              <el-avatar :size="32" :src="row.avatar || undefined">{{ firstChar(row.nickname) }}</el-avatar>
              <div>
                <div>{{ row.nickname }}</div>
                <div class="muted tiny">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180">
          <template #default="{ row }">{{ row.email || '—' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="160">
          <template #default="{ row }">
            <el-tag v-if="row.superAdmin" type="warning" size="small" effect="dark">超级管理员</el-tag>
            <el-select
              v-else-if="store.isSuperAdmin"
              :model-value="row.admin ? 'admin' : 'user'"
              size="small"
              :disabled="row.id === store.userInfo?.id"
              @change="(value: string) => changeRole(row, value)"
            >
              <el-option label="书友" value="user" />
              <el-option label="管理员" value="admin" />
            </el-select>
            <el-tag v-else :type="row.admin ? 'success' : 'info'" size="small" effect="plain">
              {{ row.admin ? '管理员' : '书友' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="points" label="积分" width="80" />
        <el-table-column label="注册时间" width="165">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              inline-prompt
              active-text="正常"
              inactive-text="禁用"
              :disabled="!canToggleStatus(row)"
              @change="(value: boolean) => toggleStatus(row, value)"
            />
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
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUsers, setUserRole, setUserStatus } from '@/api/admin'
import { useUserStore } from '@/stores/user'
import { firstChar, formatDate } from '@/utils/format'
import type { UserInfo } from '@/types'

const store = useUserStore()
const users = ref<UserInfo[]>([])
const total = ref(0)
const current = ref(1)
const size = 10
const keyword = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await getUsers({ keyword: keyword.value || undefined, current: current.value, size })
    users.value = data.records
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

function canToggleStatus(row: UserInfo) {
  if (row.id === store.userInfo?.id) return false
  if (row.superAdmin) return false
  if (row.admin && !store.isSuperAdmin) return false
  return true
}

async function toggleStatus(row: UserInfo, value: boolean) {
  const action = value ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确定${action}用户「${row.nickname}」吗？`, `${action}账号`, {
      type: 'warning'
    })
  } catch {
    return
  }
  await setUserStatus(row.id, value ? 1 : 0)
  row.status = value ? 1 : 0
  ElMessage.success(`已${action}`)
}

async function changeRole(row: UserInfo, role: string) {
  const label = role === 'admin' ? '管理员' : '书友'
  try {
    await ElMessageBox.confirm(`确定将「${row.nickname}」的角色调整为${label}吗？`, '调整角色', {
      type: 'warning'
    })
  } catch {
    return
  }
  await setUserRole(row.id, role)
  row.role = role
  row.admin = role.includes('admin')
  ElMessage.success('角色已更新')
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
  width: 260px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
