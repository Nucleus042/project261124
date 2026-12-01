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
            @keyup.enter="reloadBooks"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-tree-select
            v-model="categoryFilter"
            :data="categoryTree"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            check-strictly
            clearable
            placeholder="全部分类"
            class="sel-cat"
            @change="reloadBooks"
          />
          <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reloadBooks">
            <el-option label="上架中" :value="1" />
            <el-option label="已下架" :value="0" />
          </el-select>
          <el-button type="primary" @click="reloadBooks">查询</el-button>
          <el-button type="primary" plain class="add-btn" @click="openCreate">
            <el-icon><Plus /></el-icon>
            新增书籍
          </el-button>
        </div>

        <div class="admin-table-card">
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
            <el-table-column prop="categoryName" label="分类" width="110">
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
      </el-tab-pane>

      <el-tab-pane label="分类管理" name="categories">
        <div class="card pad toolbar">
          <span class="muted small">支持多级分类树，删除前需先清空子分类与关联书籍</span>
          <el-button type="primary" plain class="add-btn" @click="openCategoryCreate(0)">
            <el-icon><Plus /></el-icon>
            新增一级分类
          </el-button>
        </div>

        <div class="admin-table-card">
          <el-table :data="categoryTree" row-key="id" default-expand-all stripe>
            <el-table-column prop="name" label="分类名称" min-width="200" />
            <el-table-column prop="bookCount" label="在架书籍" width="110" />
            <el-table-column prop="sort" label="排序" width="90" />
            <el-table-column label="操作" width="230" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.parentId === 0"
                  size="small"
                  text
                  type="primary"
                  @click="openCategoryCreate(row.id)"
                >
                  新增子分类
                </el-button>
                <el-button size="small" text type="primary" @click="openCategoryEdit(row)">编辑</el-button>
                <el-button size="small" text type="danger" @click="removeCategory(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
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
            <el-tree-select
              v-model="bookForm.categoryId"
              :data="categoryTree"
              :props="{ label: 'name', value: 'id', children: 'children' }"
              check-strictly
              clearable
              placeholder="选择分类（支持二级）"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="封面">
            <div class="flex">
              <el-upload :show-file-list="false" :http-request="uploadCover" accept="image/*">
                <div class="cover-upload">
                  <img v-if="bookForm.cover" :src="bookForm.cover" alt="cover" />
                  <div v-else class="cover-empty">
                    <el-icon><Plus /></el-icon>
                    <span class="tiny">上传</span>
                  </div>
                </div>
              </el-upload>
              <el-button v-if="bookForm.cover" size="small" text type="danger" @click="bookForm.cover = ''">
                清除封面
              </el-button>
            </div>
          </el-form-item>
        </div>
        <el-form-item label="来源链接" prop="sourceUrl">
          <el-input v-model="bookForm.sourceUrl" maxlength="500" placeholder="http:// 或 https:// 开头，仅作跳转" />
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

    <el-dialog v-model="categoryDialog" :title="editingCategory ? '编辑分类' : '新增分类'" width="400px">
      <el-form label-position="top">
        <el-form-item label="父级分类">
          <el-select v-model="categoryForm.parentId" style="width: 100%">
            <el-option label="顶层一级分类" :value="0" />
            <el-option
              v-for="cat in parentOptions"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>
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
import { computed, onMounted, reactive, ref } from 'vue'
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
import { getCategoryTree } from '@/api/book'
import type { Book, CategoryTree } from '@/types'

const tab = ref('books')
const books = ref<Book[]>([])
const categoryTree = ref<CategoryTree[]>([])
const keyword = ref('')
const categoryFilter = ref<number | undefined>(undefined)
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

const categoryDialog = ref(false)
const editingCategory = ref<CategoryTree | null>(null)
const categoryForm = reactive({ name: '', parentId: 0, sort: 0 })

const parentOptions = computed(() =>
  categoryTree.value.filter((c) => !editingCategory.value || c.id !== editingCategory.value.id)
)

async function loadCategories() {
  categoryTree.value = await getCategoryTree()
}

async function loadBooks() {
  loading.value = true
  try {
    const data = await getAdminBooks({
      keyword: keyword.value || undefined,
      categoryId: categoryFilter.value,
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

function reloadBooks() {
  current.value = 1
  loadBooks()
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
    await Promise.all([loadBooks(), loadCategories()])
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
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？书籍历史书评将保留但不再可访问。`, '删除书籍', {
      type: 'warning'
    })
  } catch {
    return
  }
  await deleteBook(row.id)
  ElMessage.success('已删除')
  await Promise.all([loadBooks(), loadCategories()])
}

function openCategoryCreate(parentId = 0) {
  editingCategory.value = null
  categoryForm.name = ''
  categoryForm.parentId = parentId
  categoryForm.sort = categoryTree.value.length + 1
  categoryDialog.value = true
}

function openCategoryEdit(row: CategoryTree) {
  editingCategory.value = row
  categoryForm.name = row.name
  categoryForm.parentId = row.parentId || 0
  categoryForm.sort = row.sort
  categoryDialog.value = true
}

async function saveCategory() {
  if (!categoryForm.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  if (editingCategory.value) {
    await updateCategory(editingCategory.value.id, {
      name: categoryForm.name,
      parentId: categoryForm.parentId,
      sort: categoryForm.sort
    })
  } else {
    await createCategory({
      name: categoryForm.name,
      parentId: categoryForm.parentId,
      sort: categoryForm.sort
    })
  }
  ElMessage.success('已保存')
  categoryDialog.value = false
  await loadCategories()
}

async function removeCategory(row: CategoryTree) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除分类', { type: 'warning' })
  } catch {
    return
  }
  await deleteCategory(row.id)
  ElMessage.success('已删除')
  await loadCategories()
}

onMounted(async () => {
  await loadCategories()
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
  width: 220px;
}

.sel-cat {
  width: 160px;
}

.sel {
  width: 120px;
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
