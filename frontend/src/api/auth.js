// 登录相关接口。
import request from './request'

// 登录，返回 {token, username}。
export function login(username, password) {
  return request.post('/api/auth/login', { username, password })
}

// 获取当前登录用户，返回 {username}。
export function fetchMe() {
  return request.get('/api/auth/me')
}
