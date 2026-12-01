<template>
  <div>
    <el-tabs v-model="tab">
      <el-tab-pane label="论坛板块" name="boards">
        <div class="card pad toolbar">
          <span class="muted small">板块是论坛的话题分区，删除前需先清空板块下的帖子</span>
          <el-button type="primary" plain class="add-btn" @click="openBoardCreate">
            <el-icon><Plus /></el-icon>
            新增板块
          </el-button>
        </div>

        <div class="admin-table-card">
          <el-table v-loading="boardLoading" :data="boards" stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="name" label="板块名称" width="160" />
            <el-table-column prop="description" label="描述" min-width="240" />
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="openBoardEdit(row)">编辑</el-button>
                <el-button size="small" text type="danger" @click="removeBoard(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="公告与轮播" name="notices">
        <div class="card pad toolbar">
          <el-select v-model="noticeTypeFilter" placeholder="全部类型" clearable class="sel" @change="reloadNotices">
            <el-option label="公告" :value="1" />
            <el-option label="轮播图" :value="2" />
          </el-select>
          <span class="muted small">公告显示在首页侧栏，轮播图显示在首页顶部</span>
          <el-button type="primary" plain class="add-btn" @click="openNoticeCreate">
            <el-icon><Plus /></el-icon>
            新增公告 / 轮播
          </el-button>
        </div>

        <div class="admin-table-card">
          <el-table v-loading="noticeLoading" :data="notices" stripe>
            <el-table-column label="类型" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.type === 2 ? 'warning' : 'success'" effect="plain">
                  {{ row.type === 2 ? '轮播图' : '公告' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="title" label="标题" min-width="200" />
            <el-table-column label="内容" min-width="240">
              <template #default="{ row }">
                <span class="muted tiny line-clamp-1">{{ row.content }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                  {{ row.status === 1 ? '显示' : '隐藏' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="openNoticeEdit(row)">编辑</el-button>
                <el-button size="small" text type="danger" @click="removeNotice(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="pager">
          <el-pagination
            background
            layout="prev, pager, next, total"
            :total="noticeTotal"
            :page-size="pageSize"
            :current-page="noticePage"
            @current-change="changeNoticePage"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="boardDialog" :title="editingBoard ? '编辑板块' : '新增板块'" width="420px">
      <el-form label-position="top">
        <el-form-item label="板块名称">
          <el-input v-model="boardForm.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="boardForm.description" maxlength="255" />
        </el-form-item>
        <el-form-item label="排序（越小越靠前）">
          <el-input-number v-model="boardForm.sort" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="boardDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveBoard">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="noticeDialog" :title="editingNotice ? '编辑公告' : '新增公告'" width="520px">
      <el-form label-position="top">
        <el-form-item label="类型">
          <el-radio-group v-model="noticeForm.type">
            <el-radio :value="1">公告</el-radio>
            <el-radio :value="2">轮播图</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="noticeForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="noticeForm.content" type="textarea" :rows="4" maxlength="5000" show-word-limit />
        </el-form-item>
        <div class="grid-2">
          <el-form-item label="排序">
            <el-input-number v-model="noticeForm.sort" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="noticeForm.enabled" active-text="显示" inactive-text="隐藏" />
          </el-form-item>
        </div>
        <el-form-item v-if="noticeForm.type === 2" label="配图（选填，不传则使用渐变背景）">
          <div class="flex wrap">
            <el-upload :show-file-list="false" :http-request="uploadNoticeImage" accept="image/*">
              <el-button size="small">
                <el-icon><Upload /></el-icon>
                上传图片
              </el-button>
            </el-upload>
            <el-button v-if="noticeForm.image" size="small" text type="danger" @click="noticeForm.image = ''">
              清除配图
            </el-button>
          </div>
          <div v-if="noticeForm.image" class="notice-preview">
            <img :src="noticeForm.image" alt="轮播配图预览" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveNotice">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createBoard,
  createNotice,
  deleteBoard,
  deleteNotice,
  getAdminNotices,
  updateBoard,
  updateNotice,
  uploadImage
} from '@/api/admin'
import { getBoards } from '@/api/forum'
import type { Board, Notice } from '@/types'

const tab = ref('boards')
const pageSize = 10

const boards = ref<Board[]>([])
const boardLoading = ref(false)
const boardDialog = ref(false)
const editingBoard = ref<Board | null>(null)
const boardForm = reactive({ name: '', description: '', sort: 0 })

const notices = ref<Notice[]>([])
const noticeTotal = ref(0)
const noticePage = ref(1)
const noticeTypeFilter = ref<number | undefined>(undefined)
const noticeLoading = ref(false)
const noticeDialog = ref(false)
const editingNotice = ref<Notice | null>(null)
const noticeForm = reactive({ title: '', content: '', type: 1, sort: 0, enabled: true, image: '' })

const saving = ref(false)

async function loadBoards() {
  boardLoading.value = true
  try {
    boards.value = await getBoards()
  } finally {
    boardLoading.value = false
  }
}

function openBoardCreate() {
  editingBoard.value = null
  boardForm.name = ''
  boardForm.description = ''
  boardForm.sort = boards.value.length + 1
  boardDialog.value = true
}

function openBoardEdit(row: Board) {
  editingBoard.value = row
  boardForm.name = row.name
  boardForm.description = row.description || ''
  boardForm.sort = row.sort
  boardDialog.value = true
}

async function saveBoard() {
  if (!boardForm.name.trim()) {
    ElMessage.warning('请输入板块名称')
    return
  }
  saving.value = true
  try {
    if (editingBoard.value) {
      await updateBoard(editingBoard.value.id, { ...boardForm })
    } else {
      await createBoard({ ...boardForm })
    }
    ElMessage.success('已保存')
    boardDialog.value = false
    await loadBoards()
  } finally {
    saving.value = false
  }
}

async function removeBoard(row: Board) {
  await ElMessageBox.confirm(`确定删除板块「${row.name}」吗？`, '删除板块', { type: 'warning' })
  await deleteBoard(row.id)
  ElMessage.success('已删除')
  await loadBoards()
}

async function loadNotices() {
  noticeLoading.value = true
  try {
    const data = await getAdminNotices({
      type: noticeTypeFilter.value,
      current: noticePage.value,
      size: pageSize
    })
    notices.value = data.records
    noticeTotal.value = data.total
  } finally {
    noticeLoading.value = false
  }
}

function reloadNotices() {
  noticePage.value = 1
  loadNotices()
}

function changeNoticePage(page: number) {
  noticePage.value = page
  loadNotices()
}

function openNoticeCreate() {
  editingNotice.value = null
  Object.assign(noticeForm, { title: '', content: '', type: 1, sort: 0, enabled: true, image: '' })
  noticeDialog.value = true
}

function openNoticeEdit(row: Notice) {
  editingNotice.value = row
  Object.assign(noticeForm, {
    title: row.title,
    content: row.content || '',
    type: row.type,
    sort: row.sort,
    enabled: row.status !== 0,
    image: row.image || ''
  })
  noticeDialog.value = true
}

async function uploadNoticeImage(options: any) {
  noticeForm.image = await uploadImage(options.file)
  ElMessage.success('图片上传成功')
}

async function saveNotice() {
  if (!noticeForm.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: noticeForm.title,
      content: noticeForm.content,
      type: noticeForm.type,
      sort: noticeForm.sort,
      status: noticeForm.enabled ? 1 : 0,
      image: noticeForm.image || undefined
    }
    if (editingNotice.value) {
      await updateNotice(editingNotice.value.id, payload)
    } else {
      await createNotice(payload)
    }
    ElMessage.success('已保存')
    noticeDialog.value = false
    await loadNotices()
  } finally {
    saving.value = false
  }
}

async function removeNotice(row: Notice) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '删除公告', { type: 'warning' })
  await deleteNotice(row.id)
  ElMessage.success('已删除')
  await loadNotices()
}

onMounted(async () => {
  await Promise.all([loadBoards(), loadNotices()])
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

.add-btn {
  margin-left: auto;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.img-tip {
  margin-left: 10px;
}

.sel {
  width: 120px;
}

.notice-preview {
  margin-top: 8px;
  width: 240px;
  height: 110px;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--line);
}

.notice-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
