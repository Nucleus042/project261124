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
  level?: number
  levelName?: string
  nextLevelPoints?: number | null
  createTime?: string
  admin: boolean
  superAdmin?: boolean
}

export interface Category {
  id: number
  name: string
  parentId: number
  sort: number
}

export interface CategoryTree extends Category {
  bookCount: number
  children: CategoryTree[]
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
  authorLevel?: number
  authorLevelName?: string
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
  authorLevel?: number
  authorLevelName?: string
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
  authorLevel?: number
  authorLevelName?: string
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
  targetContent?: string
  targetBookId?: number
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
  label?: string
  users: number
  reviews: number
  posts: number
  bookLists?: number
}

export interface CategoryStat {
  id: number
  name: string
  count: number
}

export interface Stats {
  totalUsers: number
  totalBooks: number
  totalReviews: number
  totalPosts: number
  totalBookLists: number
  totalMarks?: number
  todayNewUsers: number
  todayNewReviews: number
  pendingRecommends: number
  pendingReports: number
  hotBooks: Book[]
  trendRange?: string
  weeklyTrend: TrendPoint[]
  categoryStats?: CategoryStat[]
}

export interface AdminOperator {
  id: number
  username: string
  nickname: string
  role: string
}

export interface OperationLog {
  id: number
  adminId: number
  adminUsername: string
  adminNickname: string
  module: string
  action: string
  targetType?: string
  targetId?: number
  detail?: string
  createTime: string
}

export interface PointLog {
  id: number
  userId: number
  action: string
  delta: number
  balance: number
  refType?: string
  refId?: number
  remark?: string
  createTime: string
}

export interface LevelRule {
  level: number
  levelName: string
  minPoints: number
  nextLevelPoints?: number | null
}

export interface PointRule {
  action: string
  name: string
  points: number
  limit: string
}

export interface PublicUser {
  id: number
  username: string
  nickname: string
  avatar?: string
  bio?: string
  points: number
  level: number
  levelName: string
  createTime?: string
  admin: boolean
  superAdmin?: boolean
  followerCount: number
  followingCount: number
  reviewCount: number
  bookListCount: number
  postCount: number
  followed: boolean
}

export interface FollowUser {
  id: number
  nickname: string
  avatar?: string
  bio?: string
  points: number
  level: number
  levelName: string
  followed: boolean
  followTime: string
}

export interface FeedItem {
  type: 'review' | 'booklist'
  id: number
  userId: number
  nickname: string
  avatar?: string
  authorLevel?: number
  authorLevelName?: string
  createTime: string
  bookId?: number
  bookTitle?: string
  bookCover?: string
  score?: number
  content?: string
  likeCount?: number
  replyCount?: number
  featured?: number
  title?: string
  description?: string
  itemCount?: number
  subscribeCount?: number
}

export interface NotificationItem {
  id: number
  userId: number
  actorId?: number
  actorNickname?: string
  actorAvatar?: string
  type: string
  title: string
  content?: string
  targetType?: string
  targetId?: number
  isRead: number
  createTime: string
}

export interface PrivateMessage {
  id: number
  senderId: number
  receiverId: number
  content: string
  isRead: number
  createTime: string
  senderNickname: string
  senderAvatar?: string
  mine: boolean
}

export interface Conversation {
  peerId: number
  peerNickname: string
  peerAvatar?: string
  peerLevel?: number
  peerLevelName?: string
  lastMessage: string
  lastTime: string
  unreadCount: number
}

export interface UnreadSummary {
  notifications: number
  messages: number
  total: number
}

export interface PageQuery {
  current?: number
  size?: number
  keyword?: string
  sortBy?: string
}
