/**
 * 滚动条自动隐藏：滚动时给滚动容器加 .is-scrolling，
 * 停止滚动 900ms 后移除，配合 main.css 让滑块只在滚动时出现。
 */
const HIDE_DELAY = 900

let timer = null
let current = null

function hide() {
  if (current) {
    current.classList.remove('is-scrolling')
  }
  current = null
}

function onScroll(event) {
  const target = event.target === document ? document.documentElement : event.target
  if (!(target instanceof HTMLElement)) {
    return
  }
  if (current && current !== target) {
    current.classList.remove('is-scrolling')
  }
  target.classList.add('is-scrolling')
  current = target
  clearTimeout(timer)
  timer = setTimeout(hide, HIDE_DELAY)
}

export function setupAutoHideScrollbars() {
  window.addEventListener('scroll', onScroll, true)
}
