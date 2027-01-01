import { nextTick, ref } from 'vue'

/**
 * 列表翻页时保持容器高度稳定。
 * 记录该列表出现过的最大高度（只增不减），翻到条目更少的最后一页时
 * 页面不会变矮，浏览器也就不会因为文档高度收缩而把滚动位置弹回顶部。
 *
 * 用法：
 *   const listRef = ref(null)
 *   const { minHeight, measure } = useStableListHeight(listRef)
 *   // 数据加载完成 / 翻页后调用 measure()
 *   <div ref="listRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
 */
export function useStableListHeight(elRef, initialHeight = 0) {
  // 首次渲染就预留高度，避免“空表格 → 有数据”时页面整体下移造成的闪烁
  const minHeight = ref(initialHeight)

  function measure() {
    nextTick(() => {
      const el = elRef.value
      if (!el) return
      const h = el.scrollHeight
      if (h > minHeight.value) minHeight.value = h
    })
  }

  function reset() {
    minHeight.value = 0
  }

  return { minHeight, measure, reset }
}
