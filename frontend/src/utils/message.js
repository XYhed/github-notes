import { ElMessage } from 'element-plus'

// 全站提示统一入口：页面内最多同时显示 3 条，超出时自动关闭最旧的一条。
// 同一条提示被连续点击重复触发时，只保留最新一条，避免刷屏覆盖页面。
const MAX_VISIBLE = 3
const queue = []
const captured = new WeakSet()
const DEFAULT_DURATION = { success: 1800, warning: 2400, error: 2800, info: 2200 }

// 取到本条提示对应的 DOM，用于需要“立即消失”时跳过退场动画
function captureEl(message) {
  const nodes = [...document.querySelectorAll('.el-message')]
    .filter((el) => el.innerText.trim() === message && !captured.has(el))
  const el = nodes[nodes.length - 1]
  if (el) captured.add(el)
  return el
}

function dismiss(item, instant = false) {
  if (instant && item.el) {
    // 直接结束过渡：旧提示立刻消失，避免与刚生成的新提示同时可见
    item.el.style.transition = 'none'
    item.el.style.opacity = '0'
  }
  item.inst.close()
}

function show(message, type = 'info', options = {}) {
  // 同一种提示（例如未登录点赞/收藏）最多同时出现 3 条：
  // 第 4 次点击时先关掉最早的一条，再生成新的一条，保证旧提示上移退场、新提示重新出现。
  const same = queue.filter((item) => item.message === message)
  while (same.length >= 3) {
    const oldest = same.shift()
    dismiss(oldest, true)
    const index = queue.indexOf(oldest)
    if (index > -1) queue.splice(index, 1)
  }

  const item = { message }
  item.inst = ElMessage({
    message,
    type,
    duration: options.duration ?? DEFAULT_DURATION[type] ?? 2200,
    // 关闭 grouping，避免同文案在退场动画期间被 Element 复用而“原地复活”
    grouping: false,
    customClass: options.customClass,
    onClose: () => {
      const index = queue.indexOf(item)
      if (index > -1) queue.splice(index, 1)
    }
  })
  item.el = captureEl(message)
  queue.push(item)
  while (queue.length > MAX_VISIBLE) {
    const oldest = queue.shift()
    if (oldest) {
      dismiss(oldest)
    }
  }
  return item.inst
}

export const showSuccess = (message, options) => show(message, 'success', options)
export const showError = (message, options) => show(message, 'error', options)
export const showWarning = (message, options) => show(message, 'warning', options)
export const showInfo = (message, options) => show(message, 'info', options)

export function warn(message, duration = 2400) {
  return show(message, 'warning', { duration })
}

// 点赞、收藏、分享这类高频操作同样走统一队列：
// 同一种提示最多同时 3 条，超出或全局超过 3 条时由 show() 关闭最旧的一条。
export function action(message, type = 'success', group = 'default', duration = 1500) {
  return show(message, type, { duration, customClass: `fe-msg-${group}` })
}
