// 登录相关接口。
import request from './request'

// 登录，返回 {token, username}。
export function login(username, password) {
  return request.post('/api/auth/login', { username, password })
}

// 修改密码（需登录），成功后前端退出登录重新登录。
export function changePassword(oldPassword, newPassword) {
  return request.post('/api/auth/change-password', { oldPassword, newPassword })
}

// 获取当前登录用户，返回 {username}。
export function fetchMe() {
  return request.get('/api/auth/me')
}
