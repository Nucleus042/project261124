const palettes: [string, string][] = [
  ['#1f4d43', '#498272'], // 松烟墨绿
  ['#2a4463', '#5a789a'], // 黛青苍蓝
  ['#714233', '#aa6e57'], // 赭石檀褐
  ['#513d5e', '#866b96'], // 暮紫丁香
  ['#6a5228', '#a9874c'], // 缃金古铜
  ['#2e4e4a', '#5f8b84'], // 墨玉青瓷
  ['#4b3b34', '#81695c'], // 焦茶书脊
  ['#24495c', '#517b8e']  // 远山青灰
]

function hashTitle(title: string): number {
  let hash = 0
  for (let i = 0; i < title.length; i++) {
    hash = (hash * 31 + title.charCodeAt(i)) % 997
  }
  return Math.abs(hash)
}

export function coverAccent(title: string): string {
  const pair = palettes[hashTitle(title) % palettes.length]
  return pair[0]
}

export function coverGradient(title: string): string {
  const pair = palettes[hashTitle(title) % palettes.length]
  return `linear-gradient(150deg, ${pair[0]} 0%, ${pair[1]} 100%)`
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
