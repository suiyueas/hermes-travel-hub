import request from './request'

// 登录
export function login(data) {
  return request.post('/auth/login', data)
}

// 注册
export function register(data) {
  return request.post('/auth/register', data)
}

// 刷新 Token
export function refreshToken(refreshToken) {
  return request.post('/auth/refresh', { refreshToken })
}

