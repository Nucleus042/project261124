import request from './request'
import type {
  AdminOperator,
  Board,
  Book,
  BookList,
  Category,
  Notice,
  OperationLog,
  PageResult,
  Post,
  Recommend,
  ReportItem,
  Review,
  Stats,
  UserInfo
} from '@/types'

// ------------------------------ 统计与日志
export const getStats = (range = '7d') =>
  request.get<any, Stats>('/admin/stats', { params: { range } })
export const getOperationLogs = (params: Record<string, any>) =>
  request.get<any, PageResult<OperationLog>>('/admin/logs', { params })
export const getLogAdmins = () =>
  request.get<any, AdminOperator[]>('/admin/logs/admins')

// ------------------------------ 用户
export const getUsers = (params: Record<string, any>) =>
  request.get<any, PageResult<UserInfo>>('/admin/users', { params })
export const setUserStatus = (id: number, status: number) =>
  request.put(`/admin/users/${id}/status`, null, { params: { status } })
export const setUserRole = (id: number, role: string) =>
  request.put(`/admin/users/${id}/role`, { role })

// ------------------------------ 书籍
export const getAdminBooks = (params: Record<string, any>) =>
  request.get<any, PageResult<Book>>('/admin/books', { params })
export const createBook = (data: Record<string, any>) => request.post<any, number>('/admin/books', data)
export const updateBook = (id: number, data: Record<string, any>) => request.put(`/admin/books/${id}`, data)
export const deleteBook = (id: number) => request.delete(`/admin/books/${id}`)
export const setBookStatus = (id: number, status: number) =>
  request.put(`/admin/books/${id}/status`, null, { params: { status } })

// ------------------------------ 分类
export const createCategory = (data: { name: string; parentId?: number; sort?: number }) =>
  request.post<any, number>('/admin/categories', data)
export const updateCategory = (id: number, data: { name: string; parentId?: number; sort?: number }) =>
  request.put(`/admin/categories/${id}`, data)
export const deleteCategory = (id: number) => request.delete(`/admin/categories/${id}`)

// ------------------------------ 推荐审核
export const getAdminRecommends = (params: Record<string, any>) =>
  request.get<any, PageResult<Recommend>>('/admin/recommends', { params })
export const approveRecommend = (id: number) =>
  request.post<any, { bookId: number }>(`/admin/recommends/${id}/approve`)
export const rejectRecommend = (id: number, reason: string) =>
  request.post(`/admin/recommends/${id}/reject`, { reason })

// ------------------------------ 内容审核
export const getAdminReviews = (params: Record<string, any>) =>
  request.get<any, PageResult<Review>>('/admin/reviews', { params })
export const setReviewStatus = (id: number, status: number) =>
  request.put(`/admin/reviews/${id}/status`, null, { params: { status } })
export const setReviewFeatured = (id: number, featured: boolean) =>
  request.put(`/admin/reviews/${id}/featured`, null, { params: { featured } })
export const deleteAdminReview = (id: number) => request.delete(`/admin/reviews/${id}`)

export const getAdminPosts = (params: Record<string, any>) =>
  request.get<any, PageResult<Post>>('/admin/posts', { params })
export const updateAdminPost = (
  id: number,
  data: { featured?: number; top?: number; status?: number }
) => request.put(`/admin/posts/${id}`, data)
export const deleteAdminPost = (id: number) => request.delete(`/admin/posts/${id}`)

export const getAdminBookLists = (params: Record<string, any>) =>
  request.get<any, PageResult<BookList>>('/admin/booklists', { params })
export const deleteAdminBookList = (id: number) => request.delete(`/admin/booklists/${id}`)

// ------------------------------ 板块
export const createBoard = (data: { name: string; description?: string; sort?: number }) =>
  request.post<any, number>('/admin/boards', data)
export const updateBoard = (id: number, data: { name: string; description?: string; sort?: number }) =>
  request.put(`/admin/boards/${id}`, data)
export const deleteBoard = (id: number) => request.delete(`/admin/boards/${id}`)

// ------------------------------ 举报
export const getAdminReports = (params: Record<string, any>) =>
  request.get<any, PageResult<ReportItem>>('/admin/reports', { params })
export const handleReport = (
  id: number,
  data: { status: number; handleResult?: string; deleteContent?: boolean; deductPoints?: number }
) => request.post(`/admin/reports/${id}/handle`, data)

// ------------------------------ 公告
export const getAdminNotices = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<Notice>>('/admin/notices', { params })
export const createNotice = (data: Record<string, any>) => request.post<any, number>('/admin/notices', data)
export const updateNotice = (id: number, data: Record<string, any>) =>
  request.put(`/admin/notices/${id}`, data)
export const deleteNotice = (id: number) => request.delete(`/admin/notices/${id}`)

// ------------------------------ 上传
export const uploadImage = (file: File) => {
  const form = new FormData()
  form.append('file', file)
  return request.post<any, string>('/upload/image', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export type { Category, Board, Notice }