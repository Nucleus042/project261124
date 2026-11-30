import request from './request'
import type { Board, PageResult, Post, Reply } from '@/types'

export const getBoards = () => request.get<any, Board[]>('/boards')

export const getPosts = (params: Record<string, any>) =>
  request.get<any, PageResult<Post>>('/posts', { params })

export const getMyPosts = (params: Record<string, any> = {}) =>
  request.get<any, PageResult<Post>>('/posts/my', { params })

export const getPost = (id: number | string) => request.get<any, Post>(`/posts/${id}`)

export const createPost = (data: { boardId: number; title: string; content: string }) =>
  request.post<any, number>('/posts', data)

export const updatePost = (id: number, data: { boardId: number; title: string; content: string }) =>
  request.put(`/posts/${id}`, data)

export const deletePost = (id: number) => request.delete(`/posts/${id}`)

export const likePost = (id: number) =>
  request.post<any, { liked: boolean; likeCount: number }>(`/posts/${id}/like`)

export const replyPost = (id: number, data: { content: string; parentId?: number }) =>
  request.post<any, Reply>(`/posts/${id}/replies`, data)

export const deleteReply = (id: number) => request.delete(`/replies/${id}`)
