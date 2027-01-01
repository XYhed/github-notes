/**
 * 发布探店笔记的临时草稿：只保存在当前页面会话的内存中。
 * 站内切换路由时仍在，刷新/重开网页即清空。
 */
let draft = null

export function readNoteDraft() {
  return draft
}

export function writeNoteDraft(value) {
  draft = value
}

export function clearNoteDraft() {
  draft = null
}
