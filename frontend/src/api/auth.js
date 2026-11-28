import request from '@/utils/request'

export function login(data) {
  return request.post('/api/auth/login', data)
}

// 登出：后端把当前 token 加入黑名单，之后该 token 无法再使用
export function logout() {
  return request.post('/api/auth/logout')
}

// 当前登录用户信息（昵称、角色）
export function me() {
  return request.get('/api/auth/me')
}
