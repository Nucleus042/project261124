import request from './request'

export interface Summary {
  books: number
  reviews: number
  posts: number
  users: number
  bookLists: number
}

export const getStatsSummary = () => request.get<any, Summary>('/stats/summary')