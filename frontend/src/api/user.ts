import request from './request'
import type { UserInfo } from '@/types'

export const getProfile = () => request.get<any, UserInfo>('/user/profile')

export const updateProfile = (data: {
  nickname?: string
  email?: string
  avatar?: string
  bio?: string
}) => request.put('/user/profile', data)

export const changePassword = (data: { oldPassword: string; newPassword: string }) =>
  request.put('/user/password', data)