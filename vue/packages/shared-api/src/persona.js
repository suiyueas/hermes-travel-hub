import request from './request'

// 获取所有可用人格
export function getPersonas() {
  return request.get('/ai-persona/list')
}

// 获取当前用户选择的人格（未设置时返回默认人格）
export function getMyPersona() {
  return request.get('/ai-persona/my')
}

// 选择人格（personaCode 为默认人格代码时恢复默认）
export function setMyPersona(personaCode) {
  return request.post('/ai-persona/my', { personaCode })
}
