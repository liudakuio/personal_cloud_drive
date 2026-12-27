// 文件相关工具：预览类型判断、blob 保存、复制文本。

const TEXT_EXTS = ['txt', 'md', 'log', 'json', 'xml', 'csv', 'js', 'css', 'html', 'java', 'py', 'yml', 'yaml', 'ini', 'sh']

// 取小写扩展名（不带点）。
export function getExtension(name = '') {
  const i = name.lastIndexOf('.')
  return i >= 0 ? name.slice(i + 1).toLowerCase() : ''
}

// 判断可预览类型：image / pdf / video / audio / text，不支持返回 null。
export function previewType(item) {
  if (!item || item.isFolder) return null
  const mime = item.mimeType || ''
  const ext = getExtension(item.name)
  if (mime.startsWith('image/') || ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp', 'svg'].includes(ext)) return 'image'
  if (mime === 'application/pdf' || ext === 'pdf') return 'pdf'
  if (mime.startsWith('video/') || ['mp4', 'webm', 'mov', 'mkv'].includes(ext)) return 'video'
  if (mime.startsWith('audio/') || ['mp3', 'wav', 'ogg', 'flac', 'm4a'].includes(ext)) return 'audio'
  if (mime.startsWith('text/') || TEXT_EXTS.includes(ext)) return 'text'
  return null
}

// 把 blob 保存为本地文件（触发浏览器下载）。
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename || 'download'
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

// 复制文本到剪贴板，成功返回 true。
export async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text)
    return true
  } catch {
    const ta = document.createElement('textarea')
    ta.value = text
    document.body.appendChild(ta)
    ta.select()
    const ok = document.execCommand('copy')
    ta.remove()
    return ok
  }
}

// 通知侧边栏刷新存储用量。
export function refreshUsage() {
  window.dispatchEvent(new CustomEvent('usage-refresh'))
}
