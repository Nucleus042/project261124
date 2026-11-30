export interface Result<T> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

export interface UserInfo {
  id: number
  username: string
  nickname: string
  email?: string
  avatar?: string
  bio?: string
  role: string
  status: number
  points: number
  createTime?: string
  admin: boolean
}

export interface Category {
  id: number
  name: string
  parentId: number
  sort: number
}

export interface Book {
  id: number
  title: string
  author: string
  intro?: string
  cover?: string
  categoryId?: number | null
  categoryName?: string
  sourceUrl?: string
  avgScore: number
  markCount: number
  reviewCount: number
  status: number
  createTime?: string
  myMark?: number | null
}

export interface BookDetail extends Book {
  wantCount: number
  readingCount: number
  readCount: number
  listCount: number
}

export interface BookMarkItem {
  id: number
  bookId: number
  status: number
  bookTitle: string
  bookAuthor: string
  bookCover?: string
  avgScore: number
  reviewCount: number
  updateTime?: string
}

export interface ReviewReply {
  id: number
  reviewId: number
  userId: number
  parentId: number
  content: string
  createTime: string
  nickname: string
  avatar?: string
  replyToNickname?: string
}

export interface Review {
  id: number
  userId: number
  bookId: number
  score: number
  content: string
  likeCount: number
  replyCount: number
  featured: number
  status: number
  createTime: string
  nickname: string
  avatar?: string
  bookTitle?: string
  liked: boolean
  longReview: boolean
  replies?: ReviewReply[]
}

export interface BookListItem {
  id: number
  bookId: number
  sort: number
  note?: string
  bookTitle: string
  bookAuthor: string
  bookCover?: string
  avgScore: number
  reviewCount: number
}

export interface BookList {
  id: number
  userId: number
  title: string
  description?: string
  isPublic: number
  subscribeCount: number
  createTime: string
  nickname: string
  avatar?: string
  itemCount: number
  subscribed: boolean
  books?: BookListItem[]
}

export interface Recommend {
  id: number
  userId: number
  title: string
  author: string
  intro?: string
  cover?: string
  sourceUrl?: string
  categoryId?: number | null
  categoryName?: string
  status: number
  rejectReason?: string
  bookId?: number | null
  createTime: string
  nickname: string
  bookAvgScore?: number
}

export interface Reply {
  id: number
  postId: number
  userId: number
  parentId: number
  content: string
  likeCount: number
  createTime: string
  nickname: string
  avatar?: string
  replyToNickname?: string
}

export interface Post {
  id: number
  boardId: number
  userId: number
  title: string
  content: string
  likeCount: number
  replyCount: number
  viewCount: number
  featured: number
  top: number
  status: number
  createTime: string
  nickname: string
  avatar?: string
  boardName?: string
  liked: boolean
  replies?: Reply[]
}

export interface Board {
  id: number
  name: string
  description?: string
  sort: number
}

export interface Notice {
  id: number
  title: string
  content?: string
  type: number
  image?: string
  sort: number
  status?: number
  createTime?: string
}

export interface ReportItem {
  id: number
  reporterId: number
  reporterName: string
  targetType: string
  targetTypeName: string
  targetId: number
  targetTitle: string
  targetOwnerId?: number
  targetOwnerName?: string
  reason: string
  status: number
  handleResult?: string
  createTime: string
  handleTime?: string
}

export interface TrendPoint {
  date: string
  users: number
  reviews: number
  posts: number
}

export interface Stats {
  totalUsers: number
  totalBooks: number
  totalReviews: number
  totalPosts: number
  totalBookLists: number
  todayNewUsers: number
  todayNewReviews: number
  pendingRecommends: number
  pendingReports: number
  hotBooks: Book[]
  weeklyTrend: TrendPoint[]
}

export interface PageQuery {
  current?: number
  size?: number
  keyword?: string
  sortBy?: string
}
