import request from './request'

export function adminLogin(data) {
  return request.post('/admin/auth/login', data)
}

export function adminRefreshToken(refreshToken) {
  return request.post('/admin/auth/refresh', { refreshToken })
}