const palettes = [
  ['#2f6f5f', '#5f9b82'],
  ['#7a4b3a', '#b07a5a'],
  ['#3c4f76', '#6f86b5'],
  ['#6b4a6e', '#a07aa8'],
  ['#8a6a2f', '#c4a05a'],
  ['#37514f', '#7c9c93']
]

export function coverGradient(title: string): string {
  let hash = 0
  for (let i = 0; i < title.length; i++) {
    hash = (hash * 31 + title.charCodeAt(i)) % 997
  }
  const pair = palettes[hash % palettes.length]
  return `linear-gradient(145deg, ${pair[0]}, ${pair[1]})`
}

export function firstChar(text?: string): string {
  return (text || '?').trim().slice(0, 1)
}

export const markText: Record<number, string> = {
  1: '想读',
  2: '在读',
  3: '读过'
}

export const recommendStatus: Record<number, { label: string; type: string }> = {
  0: { label: '待审核', type: 'warning' },
  1: { label: '已通过', type: 'success' },
  2: { label: '已驳回', type: 'danger' }
}

export const reportStatus: Record<number, { label: string; type: string }> = {
  0: { label: '待处理', type: 'warning' },
  1: { label: '已处理', type: 'success' },
  2: { label: '已驳回', type: 'info' }
}

export function excerpt(text?: string, length = 80): string {
  if (!text) return ''
  return text.length > length ? text.slice(0, length) + '…' : text
}

export function formatDate(value?: string): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

export function timeAgo(value?: string): string {
  if (!value) return ''
  const time = new Date(value.replace(' ', 'T')).getTime()
  const diff = Date.now() - time
  const minute = 60 * 1000
  if (diff < minute) return '刚刚'
  if (diff < 60 * minute) return `${Math.floor(diff / minute)} 分钟前`
  if (diff < 24 * 60 * minute) return `${Math.floor(diff / (60 * minute))} 小时前`
  if (diff < 30 * 24 * 60 * minute) return `${Math.floor(diff / (24 * 60 * minute))} 天前`
  return formatDate(value)
}

export function isSafeHttpUrl(url?: string): boolean {
  return !!url && /^https?:\/\//i.test(url.trim())
}