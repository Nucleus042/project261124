import request from './request'
import type { FeedItem, FollowUser, PageResult, Post, PublicUser, Review } from '@/types'

export const getPublicUser = (id: number | string) =>
  request.get<any, PublicUser>(`/users/${id}`)

export const toggleFollow = (id: number | string) =>
  request.post<any, { followed: boolean; followerCount: number }>(`/users/${id}/follow`)

export const getFollowing = (id: number | string, params: Record<string, any> = {}) =>
  request.get<any, PageResult<FollowUser>>(`/users/${id}/following`, { params })

export const getFollowers = (id: number | string, params: Record<string, any> = {}) =>
  request.get<any, PageResult<FollowUser>>(`/users/${id}/followers`, { params })

export const getUserReviews = (id: number | string, params: Record<string, any> = {}) =>
  request.get<any, PageResult<Review>>(`/users/${id}/reviews`, { params })

export const getUserPosts = (id: number | string, params: Record<string, any> = {}) =>
  request.get<any, PageResult<Post>>(`/users/${id}/posts`, { params })

export const getFeed = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<FeedItem>>('/feed', { params })
