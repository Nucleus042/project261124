import request from './request'
import type {
  Conversation,
  NotificationItem,
  PageResult,
  PrivateMessage,
  UnreadSummary
} from '@/types'

export const getUnreadSummary = () =>
  request.get<any, UnreadSummary>('/messages/unread-summary')

export const getNotifications = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<NotificationItem>>('/notifications', { params })

export const markNotificationRead = (id: number) =>
  request.put(`/notifications/${id}/read`)

export const markAllNotificationsRead = () =>
  request.put('/notifications/read-all')

export const deleteNotification = (id: number) =>
  request.delete(`/notifications/${id}`)

export const getConversations = () =>
  request.get<any, Conversation[]>('/messages/conversations')

export const getMessagesWith = (peerId: number | string, params: Record<string, any> = {}) =>
  request.get<any, PageResult<PrivateMessage>>(`/messages/with/${peerId}`, { params })

export const sendMessage = (data: { receiverId: number; content: string }) =>
  request.post<any, PrivateMessage>('/messages', data)

export const markConversationRead = (peerId: number | string) =>
  request.put(`/messages/with/${peerId}/read`)
