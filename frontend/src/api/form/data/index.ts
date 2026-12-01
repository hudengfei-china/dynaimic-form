import request from '@/config/axios'
import { getTemplateSchema } from '@/api/form/template'
import type {
  FormData,
  FormDataPageVO,
  FormDataDetailVO,
  FormDataVersion,
  FormDataDiffVO,
  FormDataCompareVO,
  FormDataQuery
} from './types'

// 重新导出类型，供组件以 import type { FormDataVersion } from '@/api/form/data' 方式引用
export type {
  FormData,
  FormDataPageVO,
  FormDataPageRow,
  FormDataDetailVO,
  FormDataVersion,
  FormDataDiffVO,
  FormDataDiffRow,
  FormDataDiffVersionMeta,
  FormDataCompareVO,
  FormDataCompareMeta,
  FormDataCompareRow,
  FormDataQuery,
  SchemaField
} from './types'

/** 表单数据 API（轻定制后端 /form/data/**） */

const asId = (v: any): string | undefined =>
  v === undefined || v === null ? undefined : String(v)

const parseJson = (json: any): Record<string, any> => {
  if (!json) return {}
  if (typeof json === 'object') return json
  try {
    return JSON.parse(json)
  } catch {
    return {}
  }
}

const parseFields = (fields: any[] = []): any[] =>
  fields
    .map((f) => {
      if (typeof f !== 'string') return f
      try {
        return JSON.parse(f)
      } catch {
        return undefined
      }
    })
    .filter(Boolean)

const mapRow = (raw: any) => ({
  ...raw,
  id: asId(raw.id),
  formTemplateId: asId(raw.formTemplateId),
  formVersionId: asId(raw.formVersionId),
  dataVersionId: asId(raw.dataVersionId),
  // 新接口直接下发 data 对象；老接口只有 dataJson / snapshotJson 文本
  data: raw.data && typeof raw.data === 'object' ? raw.data : parseJson(raw.dataJson ?? raw.snapshotJson),
  labels: raw.labels ?? {}
})

const mapVersion = (raw: any): FormDataVersion => ({
  ...raw,
  id: asId(raw.id),
  dataId: asId(raw.dataId),
  formTemplateId: asId(raw.formTemplateId)
})

const loadColumns = async (templateId: string): Promise<any[]> => {
  try {
    const schema = await getTemplateSchema(templateId)
    return parseFields(schema?.fields)
  } catch {
    return []
  }
}

/** 后端 SchemaField（key/label/type）→ 前端设计器字段形状（field/title/type） */
const normalizeColumn = (col: any): any => ({
  ...col,
  field: col.field ?? col.key,
  title: col.title ?? col.label,
  label: col.label ?? col.title
})

export const getDataPage = async (formTemplateId: string, query: FormDataQuery): Promise<FormDataPageVO> => {
  const raw: any = await request.get({ url: `/form/data/${formTemplateId}/page`, params: query })
  const rows = (raw?.rows ?? raw?.list ?? []).map(mapRow)
  // 后端已按「上线版本」下发动态列；缺列时才回退前端自己拉一次模板 schema
  let columns: any[] = raw?.columns ?? []
  if (!columns.length) {
    columns = await loadColumns(formTemplateId)
  }
  return {
    formTemplateId: asId(raw?.formTemplateId ?? formTemplateId),
    formCode: raw?.formCode ?? rows[0]?.formCode,
    currentVersionId: asId(raw?.currentVersionId),
    currentVersion: raw?.currentVersion ?? rows[0]?.formVersion,
    subjectType: raw?.subjectType,
    columns: columns.map(normalizeColumn),
    rows,
    total: raw?.total ?? 0,
    pageSize: raw?.pageSize ?? query.pageSize ?? 10,
    pageNo: raw?.pageNo ?? query.pageNo ?? 1,
    metaFields: (raw?.metaFields ?? []).map(normalizeColumn)
  }
}

export const getDataDetail = async (formTemplateId: string, id: string): Promise<FormDataDetailVO> => {
  const raw: any = await request.get({ url: `/form/data/${formTemplateId}/detail`, params: { id } })
  let columns: any[] = raw?.columns ?? []
  if (!columns.length) {
    const ownerId = asId(raw?.formTemplateId) || formTemplateId
    columns = await loadColumns(ownerId)
  }
  return {
    ...raw,
    id: asId(raw?.id),
    formTemplateId: asId(raw?.formTemplateId ?? formTemplateId),
    formVersionId: asId(raw?.formVersionId),
    dataVersionId: asId(raw?.dataVersionId),
    currentVersionId: asId(raw?.currentVersionId),
    data: raw?.data && typeof raw.data === 'object' ? raw.data : parseJson(raw?.dataJson),
    labels: raw?.labels ?? {},
    columns: columns.map(normalizeColumn),
    metaFields: (raw?.metaFields ?? []).map(normalizeColumn)
  }
}

export const createData = (formTemplateId: string, data: Record<string, any>) => {
  return request.post<FormData>({ url: `/form/data/${formTemplateId}/add`, data })
}

export const updateData = (formTemplateId: string, id: string, data: Record<string, any>) => {
  return request.post<FormData>({ url: `/form/data/${formTemplateId}/update`, params: { id }, data })
}

export const submitData = (formTemplateId: string, id: string) => {
  return request.post<FormData>({ url: `/form/data/${formTemplateId}/submit`, params: { id } })
}

export const changeData = (formTemplateId: string, id: string, data: Record<string, any>) => {
  return request.post<FormData>({ url: `/form/data/${formTemplateId}/change`, params: { id }, data })
}

export const deleteData = (formTemplateId: string, id: string) => {
  return request.delete<boolean>({ url: `/form/data/${formTemplateId}/delete`, params: { id } })
}

export const deleteDataBatch = (formTemplateId: string, ids: string[]) => {
  return request.delete<boolean>({
    url: `/form/data/${formTemplateId}/deleteBatch`,
    params: { ids: ids.join(',') }
  })
}

export const getDataVersionList = (formTemplateId: string, dataId: string) => {
  return request
    .get<any[]>({ url: `/form/data/${formTemplateId}/version/list`, params: { dataId } })
    .then((list) => (list || []).map(mapVersion))
}

export const getDataVersionDiff = (
  formTemplateId: string,
  dataId: string,
  ids: string[]
): Promise<FormDataDiffVO> => {
  return request
    .get<any>({ url: `/form/data/${formTemplateId}/version/diff`, params: { dataId, ids: ids.join(',') } })
    .then((raw) => {
      const versions = (raw?.versions ?? []).map((v: any) => ({
        ...v,
        id: asId(v.id),
        createBy: v.createBy ?? v.creator,
        labels: v.labels ?? {}
      }))
      // 后端已按「字段 → 各版本取值」算好矩阵时直接使用；否则按快照兜底现算
      if (raw?.rows?.length) {
        return {
          versions,
          rows: raw.rows.map((r: any) => ({
            key: r.key,
            label: r.label,
            values: r.values ?? [],
            changed: !!r.changed
          }))
        }
      }
      const keys = new Set<string>()
      versions.forEach((v: any) => Object.keys(v.data ?? {}).forEach((k) => keys.add(k)))
      const rows = Array.from(keys).map((key) => ({
        key,
        label: key,
        values: versions.map((v: any) => String(v.data?.[key] ?? '')),
        changed: new Set(versions.map((v: any) => String(v.data?.[key] ?? ''))).size > 1
      }))
      return { versions, rows }
    })
}

export const compareFormData = async (
  formTemplateId: string,
  ids: string[]
): Promise<FormDataCompareVO> => {
  const raw: any = await request.get({
    url: `/form/data/${formTemplateId}/compare`,
    params: { ids: ids.join(',') }
  })
  return {
    ...raw,
    formTemplateId: asId(raw?.formTemplateId),
    currentVersionId: asId(raw?.currentVersionId),
    datas: (raw?.datas ?? []).map((d: any) => ({
      ...d,
      id: asId(d.id),
      dataVersionId: asId(d.dataVersionId)
    })),
    columns: raw?.columns ?? [],
    metaFields: raw?.metaFields ?? [],
    rows: raw?.rows ?? [],
    totalFields: raw?.totalFields ?? 0,
    diffFields: raw?.diffFields ?? 0
  }
}
