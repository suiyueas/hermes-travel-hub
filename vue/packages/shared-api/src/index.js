// API 模块统一导出
export { default as request, configureAuth } from './request'

// 认证相关
export * from './auth'

// 管理端认证相关（独立账号体系）
export * from './adminAuth'

// 景点相关
export * from './spot'

// 美食相关
export * from './food'

// 文化内容相关
export * from './culture'

// 游记相关
export * from './travelogue'

// 行程相关
export * from './trip'

// 用户相关（排除与comment冲突的函数）
export {
  getProfile,
  updateProfile,
  updatePreferences,
  getCheckinStatus,
  checkin
} from './user'

// 收藏相关
export * from './favorite'
export * from './favoriteFolder'

// 评论相关（包含冲突的函数）
export * from './comment'

// 评价相关（排除与adminReview冲突的函数）
export {
  getReviews,
  addReview,
  toggleLike,
  deleteReview,
  getHighlights,
  addReply,
  getReplies
} from './review'

// 搜索相关
export * from './search'

// 会话相关
export * from './session'

// 通知相关
export * from './notification'

// 会员相关
export * from './member'

// 推荐相关
export * from './recommend'

// AI 人格
export * from './persona'

// 天气相关
export * from './weather'

// 消费相关
export * from './expense'

// 公开统计
export * from './stats'

// 文件上传
export * from './upload'

// 订单
export * from './order'

// RAG / 引用日志
export * from './rag'

// 管理端评价相关（包含冲突的函数）
export * from './adminReview'