// 分享接口：创建/列表/取消，以及免登录的公开分享访问。
import request from './request'

// 创建分享。expireDays 传 0 表示永久；extractCode 为空表示无提取码。
// 返回 {id, token, itemId, itemName, isFolder, hasExtractCode, expireAt, downloadCount, createdAt}。
export function createShare(itemId, extractCode, expireDays) {
  return request.post('/api/shares', { itemId, extractCode, expireDays })
}

// 我的分享列表，返回数组（每项另带 expired）。
export function listShares() {
  return request.get('/api/shares')
}

// 取消分享。
export function deleteShare(id) {
  return request.delete(`/api/shares/${id}`)
}

// 提取码放请求头 X-Extract-Code。
function codeHeaders(extractCode) {
  return extractCode ? { 'X-Extract-Code': extractCode } : {}
}

// 公开分享信息，返回 {itemName, isFolder, size, hasExtractCode, expireAt}。
export function getPublicShare(token, extractCode) {
  return request.get(`/api/public/shares/${token}`, { headers: codeHeaders(extractCode) })
}

// 浏览分享文件夹，parentId 为空表示分享根目录，返回 {items, breadcrumb}。
export function listPublicShare(token, parentId, extractCode) {
  return request.get(`/api/public/shares/${token}/list`, {
    params: { parentId: parentId ?? '' },
    headers: codeHeaders(extractCode)
  })
}

// 分享页视频/音频流式播放地址：免登录，提取码走查询参数（<video> 无法带请求头）。
export function streamPublicShareUrl(token, itemId, extractCode) {
  const q = extractCode ? `?extractCode=${encodeURIComponent(extractCode)}` : ''
  return `/api/public/shares/${token}/stream/${itemId}${q}`
}

// 下载/预览分享文件，返回 blob；inline=true 用于在线预览。
export function downloadPublicShare(token, itemId, extractCode, inline = false) {
  return request.get(`/api/public/shares/${token}/download/${itemId}`, {
    params: { inline },
    headers: codeHeaders(extractCode),
    responseType: 'blob',
    timeout: 0
  })
}
