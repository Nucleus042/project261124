import request from './request'
import type { Notice } from '@/types'

export const getNotices = (type?: number) =>
  request.get<any, Notice[]>('/notices', { params: type ? { type } : {} })