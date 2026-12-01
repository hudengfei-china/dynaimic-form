import request from '@/config/axios'
import type {
  FormSchema,
  FormTemplate,
  FormTemplatePermission,
  FormTemplateQuery,
  FormTemplateVersion,
  FormTemplateVO,
  IPage,
  UrlProbeResult,
  VersionCreateReq,
  VersionDiffVO,
  VersionPublishReq
} from './types'

/**
 * 表单模板 API（轻定制后端 yudao-module-form）
 *
 * 页面仍使用 dtps 的旧字段名（templateCode / templateName / listRoute / versionNo），
 * 本文件负责与轻定制后端字段（code / name / route / version）双向映射。
 */

const asId = (value: any): string | undefined =>
  value === undefined || value === null || value === '' ? undefined : String(value)

/**
 * 请求体里的主键：**必须保持字符串**，不能转 number。
 *
 * 后端主键是雪花 ID（19 位，如 2127331858418999297），超出 JS 的安全整数范围
 * （Number.MAX_SAFE_INTEGER = 9007199254740991）。一旦 Number(id) 就会丢精度：
 *   2127331858418999297 → 2127331858418999300
 * 后端按错 id 查不到数据，直接抛「表单模板不存在」。
 *
 * 后端 Long 字段接受 JSON 字符串（Jackson 会做字符串→Long 的强制转换），
 * 与后端把 Long 序列化成字符串返回的口径一致。
 */
const toBackendId = asId

const mapTemplate = (raw: any): FormTemplate => {
  if (!raw) return raw
  return {
    ...raw,
    id: asId(raw.id),
    templateName: raw.name ?? raw.templateName,
    templateCode: raw.code ?? raw.templateCode,
    listRoute: raw.route ?? raw.listRoute,
    schemaJson: raw.schemaJson ?? raw.conf,
    conf: raw.conf ?? raw.schemaJson,
    fields: raw.fields ?? []
  } as FormTemplate
}

const mapTemplateVO = (raw: any): FormTemplateVO => mapTemplate(raw) as FormTemplateVO

const mapVersion = (raw: any): FormTemplateVersion => {
  if (!raw) return raw
  return {
    ...raw,
    id: asId(raw.id),
    templateId: asId(raw.templateId),
    versionNo: raw.version ?? raw.versionNo,
    templateCode: raw.templateCode,
    conf: raw.conf ?? raw.schemaJson,
    fields: raw.fields ?? []
  } as FormTemplateVersion
}

const mapPage = (raw: any): IPage<FormTemplateVO> => {
  const records = raw?.list ?? raw?.records ?? []
  const total = raw?.total ?? 0
  const size = raw?.pageSize ?? raw?.size ?? 10
  const current = raw?.pageNo ?? raw?.current ?? 1
  return {
    records: records.map(mapTemplateVO),
    total,
    size,
    current,
    pages: Math.ceil(total / size)
  }
}

const toBackendTemplate = (data: FormTemplate): any => ({
  ...data,
  id: toBackendId(data.id),
  code: data.templateCode,
  name: data.templateName,
  route: data.listRoute,
  conf: (data as any).conf ?? data.schemaJson,
  schemaJson: data.schemaJson ?? (data as any).conf
})

// ========== 模板基础 ==========

export const getTemplatePage = (params: FormTemplateQuery) => {
  return request
    .get<any>({
      url: '/form/template/page',
      params: {
        ...params,
        name: params.templateName,
        code: params.templateCode
      }
    })
    .then(mapPage)
}

export const getTemplate = (id: string) => {
  return request.get<any>({ url: '/form/template/get', params: { id } }).then(mapTemplate)
}

export const checkTemplateCode = (templateCode: string, excludeId?: string) => {
  if (!templateCode) return Promise.resolve(true)
  return request
    .get<any>({ url: '/form/template/get-by-code', params: { code: templateCode } })
    .then((raw) => !raw || (!!excludeId && String(raw.id) === String(excludeId)))
}

export const createTemplate = (data: FormTemplate) => {
  return request.post<any>({ url: '/form/template/create', data: toBackendTemplate(data) }).then(mapTemplate)
}

export const updateTemplate = (data: FormTemplate) => {
  return request.put<any>({ url: '/form/template/update', data: toBackendTemplate(data) }).then(mapTemplate)
}

export const copyTemplate = (id: string) => {
  return request.post<any>({ url: '/form/template/copy', data: { id } }).then(mapTemplate)
}

// ========== 设计器草稿 ==========

export const getTemplateSchema = (id: string): Promise<FormSchema> => {
  return getTemplate(id).then((tpl: any) => ({
    name: tpl.templateName,
    conf: tpl.conf ?? tpl.schemaJson,
    fields: tpl.fields ?? []
  }))
}

export const saveTemplateSchema = (id: string, data?: FormSchema) => {
  // 后端 PUT /form/template/update-schema（注意：不是 POST，否则 405）
  return request.put<void>({
    url: '/form/template/update-schema',
    data: {
      // 雪花 ID 必须原样传字符串，转 number 会丢精度导致「表单模板不存在」
      id: toBackendId(id),
      conf: data?.conf,
      fields: data?.fields ?? [],
      schemaJson: data?.conf
    }
  })
}

// ========== 地址配置 ==========

export const connectTest = (url: string): Promise<UrlProbeResult> => {
  return request.get<any>({ url: '/form/template/connectTest', params: { url } })
}

// ========== 版本管理 ==========

export const getTemplateVersionList = (templateId: string) => {
  return request
    .get<any[]>({ url: '/form/version/list', params: { templateId } })
    .then((list) => (list || []).map(mapVersion))
}

export const createTemplateVersion = (data: VersionCreateReq) => {
  return request
    .post<any>({
      url: '/form/version/create',
      params: { templateId: data.templateId, description: data.changeLog }
    })
    .then(mapVersion)
}

export const submitPublishVersion = (data: VersionPublishReq) => {
  const versionId = data.versionIds?.[0]
  return request.post<void>({ url: '/form/version/submit-publish', params: { versionId } })
}

export const publishTemplateVersion = (versionId: string) => {
  return request.post<void>({ url: '/form/version/publish', params: { versionId } })
}

export const getTemplateVersionDiff = (versionIdA: string, versionIdB: string): Promise<VersionDiffVO[]> => {
  if (!versionIdA || !versionIdB) return Promise.resolve([])
  return request
    .get<VersionDiffVO[]>({ url: '/form/template/version/diff', params: { versionIdA, versionIdB } })
    .then((list) => list || [])
}

// ========== 版本 Schema 读写 ==========

export const getTemplateVersionSchema = (versionId: string): Promise<FormSchema> => {
  return request.get<any>({ url: '/form/version/get/schema', params: { versionId } }).then((raw) => ({
    name: raw?.name,
    conf: raw?.conf ?? raw?.schemaJson,
    fields: raw?.fields ?? []
  }))
}

/**
 * 保存指定版本的设计器画布（dtps 路径）。
 * 后端原地更新 conf / fields，不新增版本号、不改状态；已发布版本会被拒绝。
 */
export const updateTemplateVersionSchema = (versionId: string, data?: FormSchema) => {
  return request.post<void>({
    url: '/form/version/save/schema',
    params: { versionId },
    data: {
      conf: data?.conf,
      fields: data?.fields ?? []
    }
  })
}

// ========== 权限配置 ==========

export const getTemplatePermissionList = (templateId: string): Promise<FormTemplatePermission[]> => {
  if (!templateId) return Promise.resolve([])
  return request
    .get<any[]>({ url: '/form/template/permission/list', params: { templateId } })
    .then((list) =>
      (list || []).map((raw) => ({
        ...raw,
        id: asId(raw?.id),
        templateId: asId(raw?.templateId)
      }))
    )
}

/**
 * 覆盖式保存权限矩阵（后端落 form_template_permission 表）。
 * 未出现在列表里的角色 = 收回该模板的全部权限。
 */
export const saveTemplatePermission = (templateId: string, list: FormTemplatePermission[] = []) => {
  return request.post<void>({
    url: '/form/template/permission/save',
    params: { templateId },
    data: list
  })
}
