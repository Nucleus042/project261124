import request from './request'
import type { Book, BookDetail, Category, CategoryTree, PageResult } from '@/types'

export const getBooks = (params: Record<string, any>) =>
  request.get<any, PageResult<Book>>('/books', { params })

export const getHotBooks = (limit = 8, sortBy = 'score') =>
  request.get<any, Book[]>('/books/hot', { params: { limit, sortBy } })

export const getBook = (id: number | string) => request.get<any, BookDetail>(`/books/${id}`)

export const getCategories = () => request.get<any, Category[]>('/categories')

export const getCategoryTree = () => request.get<any, CategoryTree[]>('/categories/tree')
