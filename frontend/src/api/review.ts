import request from './request'
import type { PageResult, Review, ReviewReply } from '@/types'

export const getReviews = (params: {
  bookId: number | string
  sortBy?: string
  current?: number
  size?: number
}) => request.get<any, PageResult<Review>>('/reviews', { params })

export const getMyReviews = (params: { current?: number; size?: number }) =>
  request.get<any, PageResult<Review>>('/reviews/my', { params })

export const getMyBookReview = (bookId: number | string) =>
  request.get<any, Review | null>(`/reviews/my/book/${bookId}`)

export const saveReview = (data: { bookId: number; score: number; content: string }) =>
  request.post<any, { reviewId: number }>('/reviews', data)

export const updateReview = (id: number, data: { bookId: number; score: number; content: string }) =>
  request.put(`/reviews/${id}`, data)

export const deleteReview = (id: number) => request.delete(`/reviews/${id}`)

export const likeReview = (id: number) =>
  request.post<any, { liked: boolean; likeCount: number }>(`/reviews/${id}/like`)

export const replyReview = (id: number, data: { content: string; parentId?: number }) =>
  request.post<any, ReviewReply>(`/reviews/${id}/replies`, data)

export const getReviewReplies = (id: number) =>
  request.get<any, ReviewReply[]>(`/reviews/${id}/replies`)

export const deleteReviewReply = (replyId: number) =>
  request.delete(`/reviews/replies/${replyId}`)
