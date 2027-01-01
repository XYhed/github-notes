import { shareApi } from '@/api'

/**
 * 复制文本，优先使用 Clipboard API，失败时回退到 textarea + execCommand。
 */
export async function copyText(text) {
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      return true
    }
  } catch (e) {
    // 浏览器拒绝剪贴板权限时走回退方案
  }
  try {
    const el = document.createElement('textarea')
    el.value = text
    el.style.position = 'fixed'
    el.style.opacity = '0'
    document.body.appendChild(el)
    el.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(el)
    return ok
  } catch (e) {
    return false
  }
}

export function targetUrl(targetType, targetId) {
  return targetType === 1
    ? `${window.location.origin}/shops/${targetId}`
    : `${window.location.origin}/notes/${targetId}`
}

/**
 * 记录一次分享，返回最新分享量；失败返回 null（不影响复制链接）。
 */
export async function recordShare(targetType, targetId) {
  try {
    const data = await shareApi.create({ targetType, targetId, channel: 'link' })
    return data.shareCount
  } catch (e) {
    return null
  }
}
