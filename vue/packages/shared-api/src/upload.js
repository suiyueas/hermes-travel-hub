import request from './request'

/**
 * 上传图片到后端本地存储，返回可访问的 URL（存 URL 而非 base64）。
 * scene 为业务场景白名单值，决定 uploads/{scope}/{scene}/{yyyyMM}/ 目录。
 */
export function uploadImage(file, scene = 'content') {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('scene', scene)
  return request.post('/upload/image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 管理端图片上传：走管理员 JWT 专用通道（/api/admin/upload/image） */
export function adminUploadImage(file, scene = 'content') {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('scene', scene)
  return request.post('/admin/upload/image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
