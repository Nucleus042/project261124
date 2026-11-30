import request from './request'
import type { UserInfo } from '@/types'

export const login = (data: { username: string; password: string }) =>
  request.post<any, string>('/auth/login', data)

export const register = (data: {
  username: string
  password: string
  nickname?: string
  email?: string
}) => request.post<any, UserInfo>('/auth/register', data)

export const logout = () => request.post('/auth/logout')

export const getMe = () => request.get<any, UserInfo>('/auth/me')
