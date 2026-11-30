import request from './request'
import type { BookList, PageResult } from '@/types'

export const getBookLists = (params: Record<string, any>) =>
  request.get<any, PageResult<BookList>>('/booklists', { params })

export const getMyBookLists = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<BookList>>('/booklists/my', { params })

export const getSubscribedBookLists = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<BookList>>('/booklists/subscribed', { params })

export const getBookList = (id: number | string) =>
  request.get<any, BookList>(`/booklists/${id}`)

export const createBookList = (data: { title: string; description?: string; isPublic: number }) =>
  request.post<any, number>('/booklists', data)

export const updateBookList = (id: number, data: { title: string; description?: string; isPublic: number }) =>
  request.put(`/booklists/${id}`, data)

export const deleteBookList = (id: number) => request.delete(`/booklists/${id}`)

export const addBookToBookList = (id: number, data: { bookId: number; note?: string }) =>
  request.post(`/booklists/${id}/items`, data)

export const removeBookFromBookList = (id: number, bookId: number) =>
  request.delete(`/booklists/${id}/items/${bookId}`)

export const subscribeBookList = (id: number) =>
  request.post<any, { subscribed: boolean; subscribeCount: number }>(`/booklists/${id}/subscribe`)
