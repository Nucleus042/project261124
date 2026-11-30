<template>
  <div>
    <el-tabs v-model="tab">
      <el-tab-pane label="书籍管理" name="books">
        <div class="card pad toolbar">
          <el-input
            v-model="keyword"
            placeholder="搜索书名 / 作者"
            clearable
            class="kw"
            @keyup.enter="loadBooks"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="loadBooks">
            <el-option label="上架中" :value="1" />
            <el-option label="已下架" :value="0" />
          </el-select>
          <el-button type="primary" @click="loadBooks">查询</el-button>
          <el-button type="primary" plain class="add-btn" @click="openCreate">
            <el-icon><Plus /></el-icon>
            新增书籍
          </el-button>
        </div>

        <el-table v-loading="loading" :data="books" stripe class="table">
          <el-table-column label="书籍" min-width="240">
            <template #default="{ row }">
              <div class="book-cell">
                <BookCover :book="row" width="42px" radius="4px" />
                <div>
                  <div class="title">{{ row.title }}</div>
                  <div class="muted tiny">{{ row.author }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="categoryName" label="分类" width="100">
            <template #default="{ row }">{{ row.categoryName || '未分类' }}</template>
          </el-table-column>
          <el-table-column label="评分" width="80">
            <template #default="{ row }">
              <span class="score">{{ Number(row.avgScore || 0).toFixed(1) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="reviewCount" label="书评" width="70" />
          <el-table-column prop="markCount" label="标记" width="70" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                inline-prompt
                active-text="上架"
                inactive-text="下架"
                @change="(value: boolean) => toggleStatus(row, value)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeBook(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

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
      </el-tab-pane>

      <el-tab-pane label="分类管理" name="categories">
        <div class="card pad toolbar">
          <span class="muted small">分类用于书库筛选与首页导航，删除前需先清空该分类下的书籍</span>
          <el-button type="primary" plain class="add-btn" @click="openCategoryCreate">
            <el-icon><Plus /></el-icon>
            新增分类
          </el-button>
        </div>

        <el-table :data="categories" stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="name" label="分类名称" min-width="160" />
          <el-table-column prop="sort" label="排序" width="100" />
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click="openCategoryEdit(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeCategory(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="bookDialog" :title="editingBook ? '编辑书籍' : '新增书籍'" width="600px">
      <el-form ref="bookFormRef" :model="bookForm" :rules="bookRules" label-position="top">
        <div class="grid-2">
          <el-form-item label="书名" prop="title">
            <el-input v-model="bookForm.title" maxlength="150" />
          </el-form-item>
          <el-form-item label="作者" prop="author">
            <el-input v-model="bookForm.author" maxlength="100" />
          </el-form-item>
        </div>
        <div class="grid-2">
          <el-form-item label="分类">
            <el-select v-model="bookForm.categoryId" placeholder="选择分类" style="width: 100%">
              <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="封面">
            <el-upload :show-file-list="false" :http-request="uploadCover" accept="image/*">
              <div class="cover-upload">
                <img v-if="bookForm.cover" :src="bookForm.cover" alt="cover" />
                <div v-else class="cover-empty">
                  <el-icon><Plus /></el-icon>
                  <span class="tiny">上传</span>
                </div>
              </div>
            </el-upload>
          </el-form-item>
        </div>
        <el-form-item label="来源链接">
          <el-input v-model="bookForm.sourceUrl" maxlength="500" placeholder="仅作跳转，不抓取正文" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="bookForm.intro" type="textarea" :rows="5" maxlength="5000" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="bookForm.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bookDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveBook">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="categoryDialog" :title="editingCategory ? '编辑分类' : '新增分类'" width="380px">
      <el-form label-position="top">
        <el-form-item label="分类名称">
          <el-input v-model="categoryForm.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="排序（越小越靠前）">
          <el-input-number v-model="categoryForm.sort" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialog = false">取消</el-button>
        <el-button type="primary" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import BookCover from '@/components/BookCover.vue'
import {
  createBook,
  createCategory,
  deleteBook,
  deleteCategory,
  getAdminBooks,
  setBookStatus,
  updateBook,
  updateCategory,
  uploadImage
} from '@/api/admin'
import { getCategories } from '@/api/book'
import type { Book, Category } from '@/types'

const tab = ref('books')
const books = ref<Book[]>([])
const categories = ref<Category[]>([])
const keyword = ref('')
const statusFilter = ref<number | undefined>(undefined)
const current = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)

const bookDialog = ref(false)
const editingBook = ref<Book | null>(null)
const saving = ref(false)
const bookFormRef = ref<FormInstance>()
const bookForm = reactive({
  title: '',
  author: '',
  categoryId: undefined as number | undefined,
  sourceUrl: '',
  intro: '',
  cover: '',
  status: 1
})
const bookRules: FormRules = {
  title: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }]
}

const categoryDialog = ref(false)
const editingCategory = ref<Category | null>(null)
const categoryForm = reactive({ name: '', sort: 0 })

async function loadBooks() {
  loading.value = true
  try {
    const data = await getAdminBooks({
      keyword: keyword.value || undefined,
      status: statusFilter.value,
      current: current.value,
      size
    })
    books.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function changePage(page: number) {
  current.value = page
  loadBooks()
}

function openCreate() {
  editingBook.value = null
  Object.assign(bookForm, {
    title: '',
    author: '',
    categoryId: undefined,
    sourceUrl: '',
    intro: '',
    cover: '',
    status: 1
  })
  bookDialog.value = true
}

function openEdit(row: Book) {
  editingBook.value = row
  Object.assign(bookForm, {
    title: row.title,
    author: row.author,
    categoryId: row.categoryId ?? undefined,
    sourceUrl: row.sourceUrl || '',
    intro: row.intro || '',
    cover: row.cover || '',
    status: row.status
  })
  bookDialog.value = true
}

async function uploadCover(options: any) {
  bookForm.cover = await uploadImage(options.file)
  ElMessage.success('封面上传成功')
}

async function saveBook() {
  if (!bookFormRef.value) return
  const valid = await bookFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...bookForm, categoryId: bookForm.categoryId ?? null }
    if (editingBook.value) {
      await updateBook(editingBook.value.id, payload)
      ElMessage.success('书籍已更新')
    } else {
      await createBook(payload)
      ElMessage.success('书籍已创建')
    }
    bookDialog.value = false
    await loadBooks()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: Book, value: boolean) {
  await setBookStatus(row.id, value ? 1 : 0)
  row.status = value ? 1 : 0
  ElMessage.success(value ? '已上架' : '已下架')
}

async function removeBook(row: Book) {
  await ElMessageBox.confirm(`确定删除《${row.title}》吗？书籍历史书评将保留但不再可访问。`, '删除书籍', {
    type: 'warning'
  })
  await deleteBook(row.id)
  ElMessage.success('已删除')
  await loadBooks()
}

function openCategoryCreate() {
  editingCategory.value = null
  categoryForm.name = ''
  categoryForm.sort = (categories.value.length + 1) * 1
  categoryDialog.value = true
}

function openCategoryEdit(row: Category) {
  editingCategory.value = row
  categoryForm.name = row.name
  categoryForm.sort = row.sort
  categoryDialog.value = true
}

async function saveCategory() {
  if (!categoryForm.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  if (editingCategory.value) {
    await updateCategory(editingCategory.value.id, { name: categoryForm.name, sort: categoryForm.sort })
  } else {
    await createCategory({ name: categoryForm.name, sort: categoryForm.sort })
  }
  ElMessage.success('已保存')
  categoryDialog.value = false
  categories.value = await getCategories()
}

async function removeCategory(row: Category) {
  await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除分类', { type: 'warning' })
  await deleteCategory(row.id)
  ElMessage.success('已删除')
  categories.value = await getCategories()
}

onMounted(async () => {
  const categoryData = await getCategories()
  categories.value = categoryData
  await loadBooks()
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

.kw {
  width: 240px;
}

.sel {
  width: 130px;
}

.add-btn {
  margin-left: auto;
}

.table {
  border-radius: 12px;
  overflow: hidden;
}

.book-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 14px;
}

.score {
  color: var(--accent);
  font-weight: 600;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.cover-upload {
  width: 74px;
  height: 100px;
  border-radius: 6px;
  border: 1px dashed var(--line);
  overflow: hidden;
  display: grid;
  place-items: center;
  background: #faf7f0;
  cursor: pointer;
}

.cover-upload img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: var(--muted);
}

@media (max-width: 720px) {
  .kw {
    width: 100%;
  }
  .grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
