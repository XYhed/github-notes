// 全站输入框：连续回车最多 3 次，其余行为保持不变
const MAX_CONSECUTIVE_ENTER = 3

export function setupEnterLimit() {
  let currentTarget = null
  let count = 0

  function reset() {
    currentTarget = null
    count = 0
  }

  document.addEventListener(
    'keydown',
    (event) => {
      if (event.key !== 'Enter' || event.isComposing) return
      const el = event.target
      if (!(el instanceof HTMLElement)) return
      if (!['INPUT', 'TEXTAREA'].includes(el.tagName)) return
      if (currentTarget === el) {
        count += 1
      } else {
        currentTarget = el
        count = 1
      }
      if (count > MAX_CONSECUTIVE_ENTER) {
        event.preventDefault()
        event.stopPropagation()
      }
    },
    true
  )

  document.addEventListener(
    'keydown',
    (event) => {
      if (event.key !== 'Enter') reset()
    },
    true
  )

  document.addEventListener('focusin', reset, true)
}
