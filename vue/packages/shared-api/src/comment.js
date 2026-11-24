import request from './request'

// 发表评论
export function createComment(data) {
  return request.post('/comments', data)
}

// 获取游记的一级评论
export function getTopLevelComments(travelogueId, params) {
  return request.get(`/comments/travelogue/${travelogueId}`, { params })
}

// 获取子评论
export function getChildComments(parentId, params) {
  return request.get(`/comments/${parentId}/children`, { params })
}

// 点赞/取消点赞评论
export function toggleCommentLike(commentId) {
  return request.post(`/comments/${commentId}/like`)
}

// 删除评论
export function deleteComment(commentId) {
  return request.delete(`/comments/${commentId}`)
}

// 点赞/取消点赞游记
export function toggleTravelogueLike(travelogueId) {
  return request.post(`/comments/travelogue/${travelogueId}/like`)
}

// 获取游记点赞状态
export function getTravelogueLikeStatus(travelogueId) {
  return request.get(`/comments/travelogue/${travelogueId}/like-status`)
}

// 关注/取消关注用户
export function toggleFollow(userId) {
  return request.post(`/comments/follow/${userId}`)
}

// 获取关注状态
export function getFollowStatus(userId) {
  return request.get(`/comments/follow-status/${userId}`)
}
