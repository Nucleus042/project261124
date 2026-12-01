import request from './request'
import type { LevelRule, PageResult, PointLog, PointRule } from '@/types'

export const getPointLogs = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<PointLog>>('/points/logs', { params })

export const getPointRules = () =>
  request.get<any, { levels: LevelRule[]; actions: PointRule[] }>('/points/rules')
