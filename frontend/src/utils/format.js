// 大小和时间格式化工具。

// 字节数转可读大小，如 1.5 MB。
export function formatSize(bytes) {
  if (bytes === null || bytes === undefined) return '-'
  if (bytes === 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1)
  const value = bytes / 1024 ** i
  return `${value >= 100 ? Math.round(value) : value.toFixed(1)} ${units[i]}`
}

// 时间转 "2026-12-27 09:30"，空值返回 '-'。
export function formatTime(value) {
  if (!value) return '-'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

// 距过期还剩几天（向上取整），已过期返回 0，无过期时间返回 null。
export function daysUntil(value) {
  if (!value) return null
  const diff = new Date(value).getTime() - Date.now()
  return diff <= 0 ? 0 : Math.ceil(diff / 86400000)
}
