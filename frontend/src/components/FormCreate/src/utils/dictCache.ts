/**
 * 字典数据共享缓存（模块级，跨组件实例复用）：
 *
 * - 字典类型列表（系统字典含 remark / 场景业务字典含 description）：
 *   由 useDictSelectRule 在设计器页面挂载时写入；
 * - 场景业务字典项：由 DictSelect 首次拉取后写入；
 * - useDictSelectRule 在设计器页面 setup（进入页面）时清空全部缓存，
 *   保证「从其他页面返回设计页面」时画布重新拉取最新字典数据；
 *   而同一次会话内的「预览弹窗」等后续实例直接命中缓存，零额外请求。
 */

import type { FormDictItemVO } from '@/api/form/dict'

/** 字典类型原始列表：source（system / scene）-> 列表 */
const dictTypesCache = new Map<string, any[]>()
/** 字典类型描述兜底缓存（共享缓存未命中且已请求过）：source:type -> 描述 */
const descCache = new Map<string, string>()
/** 场景业务字典项缓存：dictCode -> 字典项列表 */
const sceneItemsCache = new Map<string, FormDictItemVO[]>()

export const dictCache = {
  /** 清空全部缓存（设计器页面重新进入时调用，画布将重新拉取最新数据） */
  clear() {
    dictTypesCache.clear()
    descCache.clear()
    sceneItemsCache.clear()
  },

  setDictTypes(source: string, list: any[]) {
    dictTypesCache.set(source, list ?? [])
  },

  getDictTypes(source: string): any[] | undefined {
    return dictTypesCache.get(source)
  },

  getSceneItems(dictCode: string): FormDictItemVO[] | undefined {
    return sceneItemsCache.get(dictCode)
  },

  setSceneItems(dictCode: string, items: FormDictItemVO[]) {
    sceneItemsCache.set(dictCode, items ?? [])
  },

  setDescription(source: string | undefined, type: string | undefined, desc: string) {
    if (!type) return
    descCache.set(`${source ?? 'system'}:${type}`, desc)
  },

  /**
   * 同步读字典类型描述：
   * - 返回 undefined 表示缓存未命中（调用方需自行兜底请求）；
   * - 返回 '' 表示命中且该字典无描述（无需再请求）。
   */
  getDictDescription(source: string | undefined, type: string | undefined): string | undefined {
    if (!type) return ''
    const key = `${source ?? 'system'}:${type}`
    if (descCache.has(key)) return descCache.get(key)!
    const list = dictTypesCache.get(source ?? 'system')
    if (!list) return undefined
    const desc =
      source === 'scene'
        ? ((list as any[]).find((d) => d.dictCode === type)?.description ?? '')
        : ((list as any[]).find((t) => t.type === type)?.remark ?? '')
    descCache.set(key, desc)
    return desc
  }
}
