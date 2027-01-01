// 文本域输入逻辑与留言框一致：随内容自动增高，连续空行最多 max 个，退格删除不受影响
export function guardEnter(event, max = 3) {
  if (event.isComposing || event.key !== 'Enter') return
  const el = event.target
  if (!el || typeof el.value !== 'string') return
  const cursor = el.selectionStart ?? el.value.length
  const before = el.value.slice(0, cursor)
  const trailing = (before.match(/\n*$/) || [''])[0].length
  if (trailing >= max) event.preventDefault()
}
