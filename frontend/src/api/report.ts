import request from './request'

export const submitReport = (data: { targetType: string; targetId: number; reason: string }) =>
  request.post<any, number>('/reports', data)