import { FieldPermissionType } from '@/components/SimpleProcessDesignerV2/src/consts'
import { registerComponent } from '@/utils/routerHelper'
import { decodeFields, setConfAndFields2 } from '@/utils/formCreate'

/** 与 BpmModelFormType 保持一致：NORMAL=10，CUSTOM=20 */
export const WorkflowFormMode = {
  NORMAL: 10,
  CUSTOM: 20
} as const

export type WorkflowFormModeValue = (typeof WorkflowFormMode)[keyof typeof WorkflowFormMode]

export interface WorkflowFormParams {
  mode: WorkflowFormModeValue
  processInstanceId?: string
  businessKey?: string
  conf?: string
  fields?: string[]
  values?: Record<string, any>
  fieldPermissions?: Record<string, string>
  writableFields?: string[]
  viewPath?: string
  createPath?: string
}

/**
 * 动态表单 businessKey 解析：剥离前缀得到业务行 id。
 * 与后端 FormConstants.BUSINESS_KEY_PREFIX_DATA / BUSINESS_KEY_PREFIX_VERSION 保持一致：
 *   form-data:{id}    -> { type: 'data', id }
 *   form-version:{id} -> { type: 'version', id }
 *   裸 id（存量流程）   -> { type: '', id: 原值 }
 */
export interface ParsedFormBusinessKey {
  type: 'data' | 'version' | ''
  id: string
}

export const parseFormBusinessKey = (businessKey?: string | null): ParsedFormBusinessKey => {
  const value = (businessKey ?? '').trim()
  const matched = /^form-(data|version):(.+)$/.exec(value)
  if (matched) {
    return { type: matched[1] as 'data' | 'version', id: matched[2].trim() }
  }
  return { type: '', id: value }
}

export const isCustomFormMode = (formType: unknown): boolean =>
  formType === WorkflowFormMode.CUSTOM || formType === 'CUSTOM'

export const normalizeWorkflowFormMode = (formType: unknown): WorkflowFormModeValue =>
  isCustomFormMode(formType) ? WorkflowFormMode.CUSTOM : WorkflowFormMode.NORMAL

/**
 * 从审批详情 / 打印数据构造统一渲染参数。
 * 两种来源的字段保持一致，后续 NORMAL/CUSTOM 都消费同一份 params。
 */
export const buildWorkflowFormParams = (data: any): WorkflowFormParams => {
  const definition = data?.processDefinition ?? data?.processInstance?.processDefinition ?? {}
  const instance = data?.processInstance ?? {}
  return {
    mode: normalizeWorkflowFormMode(definition.formType),
    processInstanceId: instance.id ?? data?.id,
    businessKey: instance.businessKey ?? data?.businessKey,
    conf: definition.formConf ?? '',
    fields: definition.formFields ?? [],
    values: instance.formVariables ?? data?.formVariables ?? {},
    fieldPermissions: data?.formFieldsPermission ?? {},
    writableFields: [],
    viewPath: definition.formCustomViewPath ?? '',
    createPath: definition.formCustomCreatePath ?? ''
  }
}

/** 从流程定义（发起页）构造统一参数 */
export const buildWorkflowFormParamsFromDefinition = (row: any, variables?: any): WorkflowFormParams => ({
  mode: normalizeWorkflowFormMode(row?.formType),
  conf: row?.formConf ?? '',
  fields: row?.formFields ?? [],
  values: variables ?? {},
  createPath: row?.formCustomCreatePath ?? '',
  viewPath: row?.formCustomViewPath ?? ''
})

/** 移除不属于表单字段的流程变量，避免审批预测/重新发起失败 */
export const sanitizeFormVariables = (variables?: Record<string, any>, fields?: string[]): Record<string, any> => {
  if (!variables) return {}
  const allowed = new Set<string>(fields ?? [])
  if (allowed.size === 0) {
    try {
      decodeFields(fields ?? []).forEach((rule: any) => rule?.field && allowed.add(String(rule.field)))
    } catch {
      // ignore invalid fields
    }
  }
  const result: Record<string, any> = {}
  Object.keys(variables).forEach((key) => {
    if (allowed.size === 0 || allowed.has(key)) {
      result[key] = variables[key]
    }
  })
  return result
}

/** NORMAL 表单统一渲染（含字段权限应用） */
export const applyNormalWorkflowForm = async (
  target: any,
  params: WorkflowFormParams,
  options?: {
    fApi?: any
    readonly?: boolean
    withIndex?: boolean
    enhance?: boolean
    hideButtons?: boolean
  }
): Promise<string[]> => {
  await setConfAndFields2(
    target,
    params.conf ?? '',
    params.fields ?? [],
    params.values ?? {},
    { withIndex: options?.withIndex, enhance: options?.enhance }
  )

  const writableFields: string[] = []
  const permissions = params.fieldPermissions ?? {}
  Object.keys(permissions).forEach((field) => {
    const permission = permissions[field]
    if (permission === FieldPermissionType.READ) {
      options?.fApi?.disabled?.(true, field)
    } else if (permission === FieldPermissionType.WRITE) {
      options?.fApi?.disabled?.(false, field)
      writableFields.push(field)
    } else if (permission === FieldPermissionType.NONE) {
      options?.fApi?.hidden?.(true, field)
    }
  })
  if (options?.readonly) {
    options?.fApi?.disabled?.(true)
  }
  if (options?.hideButtons !== false) {
    options?.fApi?.btn?.show?.(false)
    options?.fApi?.resetBtn?.show?.(false)
  }
  params.writableFields = writableFields
  return writableFields
}

/** 审批操作时收集可写字段变量 */
export const collectWritableVariables = (fApi: any, params: WorkflowFormParams): Record<string, any> => {
  const result: Record<string, any> = {}
  const fields = params.writableFields ?? []
  fields.forEach((field) => {
    result[field] = fApi?.getValue?.(field)
  })
  return result
}

/** CUSTOM 业务表单组件统一解析 */
export const resolveBusinessFormComponent = (viewPath?: string) =>
  viewPath ? registerComponent(viewPath) : undefined
