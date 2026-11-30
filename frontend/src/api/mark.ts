import request from './request'
import type { BookMarkItem, PageResult } from '@/types'

export const setMark = (bookId: number, status: number) =>
  request.put(`/marks/${bookId}`, null, { params: { status } })

export const removeMark = (bookId: number) => request.delete(`/marks/${bookId}`)

export const getMyMarks = (params: { status?: number; current?: number; size?: number }) =>
  request.get<any, PageResult<BookMarkItem>>('/marks/me', { params })

export const getMyMark = (bookId: number) => request.get<any, number | null>(`/marks/me/${bookId}`)