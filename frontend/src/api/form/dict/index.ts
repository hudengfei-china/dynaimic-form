import request from '@/config/axios'
import type { IPage } from '@/api/form/template/types'

export * from './types'

/** 表单字典 API（轻定制后端 /form/dict/**） */

const asId = (v: any): string | undefined =>
  v === undefined || v === null ? undefined : String(v)

const stripPrefix = (remark: any): string =>
  String(remark ?? '').replace(/^\[FORM_DESIGNER\]/, '')

const mapDict = (raw: any): any => {
  if (!raw) return raw
  return {
    ...raw,
    id: asId(raw.id),
    dictName: raw.name ?? raw.dictName,
    dictCode: raw.type ?? raw.dictCode,
    description: stripPrefix(raw.remark ?? raw.description),
    status: raw.status,
    itemCount: raw.itemCount ?? 0,
    enabledItemCount: raw.enabledItemCount ?? 0,
    usedTemplateCount: raw.usedTemplateCount ?? 0
  }
}

const mapItem = (raw: any, dictId?: string): any => {
  if (!raw) return raw
  return {
    ...raw,
    id: asId(raw.id),
    dictId: asId(raw.dictId ?? dictId),
    itemText: raw.label ?? raw.itemText,
    itemValue: raw.value ?? raw.itemValue,
    sortOrder: raw.sort ?? raw.sortOrder,
    description: raw.remark ?? raw.description,
    // 字典项状态语义相反：yudao 0=启用，dtps 页面 1=启用
    status: raw.status === 0 ? 1 : 0
  }
}

/**
 * 请求体里的主键必须保持字符串：雪花 ID（19 位）超出 JS 安全整数范围，
 * Number(id) 会丢精度（…297 → …300），后端按错 id 查不到数据。
 * 后端 Long 字段接受 JSON 字符串。
 */
const toBackendDict = (data: any) => ({
  ...data,
  id: asId(data.id),
  name: data.dictName,
  type: data.dictCode,
  remark: data.description
})

const toBackendItem = (data: any) => ({
  ...data,
  id: asId(data.id),
  label: data.itemText,
  value: data.itemValue,
  sort: data.sortOrder,
  remark: data.description,
  status: data.status === 1 ? 0 : 1
})

const mapPage = (raw: any): IPage<any> => {
  const list = raw?.list ?? raw?.records ?? []
  return {
    records: list.map(mapDict),
    total: raw?.total ?? 0,
    size: raw?.pageSize ?? raw?.size ?? 10,
    current: raw?.pageNo ?? raw?.current ?? 1,
    pages: Math.ceil((raw?.total ?? 0) / (raw?.pageSize ?? raw?.size ?? 10))
  }
}

export const getFormDictPage = (params: any) => {
  return request
    .get<any>({
      url: '/form/dict/list',
      params: { ...params, name: params.dictName, type: params.dictCode }
    })
    .then(mapPage)
}

export const getFormDictListAll = () => {
  return request.get<any[]>({ url: '/form/dict/listAll' }).then((list) => (list || []).map(mapDict))
}

export const getFormDictById = (id: string) => {
  return request.get<any>({ url: '/form/dict/queryById', params: { id } }).then(mapDict)
}

export const getFormDictByCode = (dictCode: string) => {
  return request.get<any>({ url: '/form/dict/queryByCode', params: { dictCode } }).then(mapDict)
}

export const checkFormDictCode = (dictCode: string, excludeId?: string) => {
  return request
    .get<boolean>({ url: '/form/dict/checkCode', params: { dictCode, excludeId } })
}

export const createFormDict = (data: any) => {
  return request.post<any>({ url: '/form/dict/add', data: toBackendDict(data) }).then(mapDict)
}

export const updateFormDict = (data: any) => {
  return request.put<any>({ url: '/form/dict/edit', data: toBackendDict(data) }).then(mapDict)
}

export const deleteFormDict = (id: string) => {
  return request.delete<void>({ url: '/form/dict/delete', params: { id } })
}

export const deleteFormDictBatch = (ids: string[]) => {
  return request.delete<void>({ url: '/form/dict/deleteBatch', params: { ids: ids.join(',') } })
}

export const getFormDictUsage = (dictCode: string) => {
  return request.get<any[]>({ url: '/form/dict/usage', params: { dictCode } }).then((list) =>
    (list || []).map((raw) => ({
      ...raw,
      location: raw?.location || '模板 conf',
      fieldKeys: raw?.fieldKeys || []
    }))
  )
}

export const getFormDictItemPage = (params: any) => {
  const status =
    params.status === undefined || params.status === null || params.status === ''
      ? undefined
      : params.status === 1
        ? 0
        : 1
  return request
    .get<any>({
      url: '/form/dict/item/page',
      params: {
        ...params,
        dictType: params.dictType ?? params.dictId,
        label: params.itemText,
        status
      }
    })
    .then((raw) => {
      const list = raw?.list ?? raw?.records ?? []
      return {
        records: list.map((item: any) => mapItem(item, params.dictId)),
        total: raw?.total ?? 0,
        size: raw?.pageSize ?? 10,
        current: raw?.pageNo ?? 1,
        pages: Math.ceil((raw?.total ?? 0) / (raw?.pageSize ?? 10))
      }
    })
}

export const getFormDictItemList = async (dictId: string) => {
  // mapItem 第二参数是 dictId（雪花 ID 字符串），不是 dictCode——编辑/禁用回传时后端按 Long 反序列化
  return request
    .get<any[]>({ url: '/form/dict/item/list', params: { dictId } })
    .then((list) => (list || []).map((item) => mapItem(item, dictId)))
}

export const getDictItemListByCode = (dictCode: string) => {
  return request
    .get<any[]>({ url: '/form/dict/item/listByCode', params: { dictCode } })
    .then((list) => (list || []).map((item) => mapItem(item)))
}

export const createFormDictItem = (data: any) => {
  return request.post<any>({ url: '/form/dict/item/add', data: toBackendItem(data) }).then(mapItem)
}

export const updateFormDictItem = (data: any) => {
  return request.put<any>({ url: '/form/dict/item/edit', data: toBackendItem(data) }).then(mapItem)
}

export const deleteFormDictItem = (id: string) => {
  return request.delete<void>({ url: '/form/dict/item/delete', params: { id } })
}

export const deleteFormDictItemBatch = (ids: string[]) => {
  return request.delete<void>({ url: '/form/dict/item/deleteBatch', params: { ids: ids.join(',') } })
}

export const getFormDictItemUsage = (dictId: string, itemValue: string) => {
  if (!dictId || itemValue === undefined || itemValue === null) return Promise.resolve([])
  return request
    .get<any[]>({ url: '/form/dict/item/usage', params: { dictId, itemValue } })
    .then((list) =>
      (list || []).map((raw) => ({
        ...raw,
        location: raw?.location || '模板 conf',
        fieldKeys: raw?.fieldKeys || []
      }))
    )
}
