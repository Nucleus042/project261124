import request from './request'
import type { Book, BookDetail, Category, PageResult } from '@/types'

export const getBooks = (params: Record<string, any>) =>
  request.get<any, PageResult<Book>>('/books', { params })

export const getHotBooks = (limit = 8) =>
  request.get<any, Book[]>('/books/hot', { params: { limit } })

export const getBook = (id: number | string) => request.get<any, BookDetail>(`/books/${id}`)

export const getCategories = () => request.get<any, Category[]>('/categories')