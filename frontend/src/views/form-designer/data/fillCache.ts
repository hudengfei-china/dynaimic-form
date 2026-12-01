/**
 * 表单数据「列表 → 详情/编辑页」一次性行数据缓存。
 *
 * <p>列表跳转前写入行数据，详情路由页首次渲染时命中即直接渲染，省掉一次详情请求；
 * 直接访问 URL / 刷新页面时缓存未命中，仍走正常详情请求。
 *
 * <p>用模块级单例而非 Pinia：作用域小、生命周期短。取用时「take 即清」并按 id 校验，
 * 避免多标签页/切换数据行时缓存串号。
 */
import type { FormDataPageRow } from '@/api/form/data'

let cached: FormDataPageRow | null = null

/** 列表跳转前缓存行数据 */
export const cacheFillRow = (row: FormDataPageRow) => {
  cached = row
}

/**
 * 取出并清空缓存；id 不匹配（或已取走）返回 null，防止串到别的明细。
 *
 * @param id 目标数据行 id
 */
export const takeFillRow = (id: string): FormDataPageRow | null => {
  const row = cached?.id === id ? cached : null
  cached = null
  return row
}
