// 统一 axios 实例：自动带 token，解包 {code,message,data}，401 跳登录页。
import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({ timeout: 60000 })

// 请求拦截：有 token 就带上 Authorization 头。
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 是否在公开分享页或登录页（这类页面 401 不跳登录）。
function isPublicPage() {
  return location.pathname.startsWith('/share/') || location.pathname === '/login'
}

// 响应拦截：文件流直接返回 blob；普通接口 code 非 0 抛错并弹中文提示。
request.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') return response.data
    const body = response.data || {}
    if (body.code === 0) return body.data
    const err = new Error(body.message || '请求失败')
    err.code = body.code
    if (body.code === 401) handleUnauthorized()
    else ElMessage.error(err.message)
    return Promise.reject(err)
  },
  async (error) => {
    // 下载/预览失败时后端可能返回 JSON 格式的 blob，先解析出 message。
    let message = '网络异常，请稍后重试'
    const data = error.response?.data
    if (data instanceof Blob) {
      try {
        const parsed = JSON.parse(await data.text())
        if (parsed.message) message = parsed.message
      } catch { /* 不是 JSON 就用默认提示 */ }
    } else if (data?.message) {
      message = data.message
    }
    if (error.response?.status === 401) handleUnauthorized()
    else if (!axios.isCancel(error)) ElMessage.error(message)
    const err = new Error(message)
    err.status = error.response?.status
    err.canceled = axios.isCancel(error)
    return Promise.reject(err)
  }
)

// 未登录处理：清掉 token 并跳登录页（公开页不跳）。
function handleUnauthorized() {
  if (isPublicPage()) return
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  if (location.pathname !== '/login') {
    location.href = `/login?redirect=${encodeURIComponent(location.pathname + location.search)}`
  }
}

export default request
