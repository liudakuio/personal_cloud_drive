// 云盘文件接口：列表、文件夹、上传、下载、预览、回收站、用量。
import request from './request'

// 文件列表。params: {parentId, category, keyword, sortBy, sortDir}
// 返回 {items, breadcrumb}，item 字段见接口契约 DriveItem。
export function listItems(params) {
  return request.get('/api/drive/list', { params })
}

// 新建文件夹。
export function createFolder(parentId, name) {
  return request.post('/api/drive/folders', { parentId, name })
}

// 重命名文件或文件夹。
export function renameItem(id, name) {
  return request.put(`/api/drive/items/${id}/rename`, { name })
}

// 上传单个文件（多文件由页面循环调用）。onProgress(percent)，signal 用于取消。
export function uploadFile(file, parentId, onProgress, signal) {
  const form = new FormData()
  form.append('file', file)
  form.append('parentId', parentId)
  return request.post('/api/drive/upload', form, {
    signal,
    timeout: 0, // 大文件不设超时
    onUploadProgress: (e) => {
      if (onProgress && e.total) onProgress(Math.round((e.loaded / e.total) * 100))
    }
  })
}

// 下载文件，返回 blob（带 token，不用裸链接）。
export function downloadItem(id) {
  return request.get(`/api/drive/items/${id}/download`, { responseType: 'blob', timeout: 0 })
}

// 预览文件，返回 blob。
// 视频/音频流式播放地址：<video> 无法带请求头，token 走查询参数（后端仅 stream 接口接受）。
export function streamItemUrl(id) {
  const token = localStorage.getItem('token') || ''
  return `/api/drive/items/${id}/stream?access_token=${encodeURIComponent(token)}`
}

export function previewItem(id) {
  return request.get(`/api/drive/items/${id}/preview`, { responseType: 'blob', timeout: 0 })
}

// 批量删除（进回收站）。
export function batchDelete(ids) {
  return request.post('/api/drive/items/batch-delete', { ids })
}

// 回收站列表，返回 {items}，item 另带 deletedAt、expireAt。
export function listTrash() {
  return request.get('/api/drive/trash')
}

// 从回收站还原。
export function restoreTrash(ids) {
  return request.post('/api/drive/trash/restore', { ids })
}

// 彻底删除回收站文件。
export function deleteTrash(ids) {
  return request.post('/api/drive/trash/delete', { ids })
}

// 清空回收站。
export function emptyTrash() {
  return request.post('/api/drive/trash/empty')
}

// 存储用量，返回 {usedBytes, fileCount, folderCount, trashBytes, totalBytes}。
export function fetchUsage() {
  return request.get('/api/drive/usage')
}
