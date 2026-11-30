import request from './request'
import type { PageResult, Recommend } from '@/types'

export const submitRecommend = (data: {
  title: string
  author: string
  intro?: string
  cover?: string
  sourceUrl?: string
  categoryId?: number | null
}) => request.post<any, number>('/recommends', data)

export const checkRecommend = (params: { title: string; author: string }) =>
  request.get<any, { exists: boolean; bookId?: number; bookTitle?: string; pending?: boolean; message?: string }>(
    '/recommends/check',
    { params }
  )

export const getMyRecommends = (params: { current?: number; size?: number } = {}) =>
  request.get<any, PageResult<Recommend>>('/recommends/me', { params })