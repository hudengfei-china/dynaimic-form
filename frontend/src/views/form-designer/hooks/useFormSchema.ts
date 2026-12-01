import { computed, onMounted, reactive, ref, unref } from 'vue'
import { getTemplate, getTemplateSchema } from '@/api/form'
import { getDictItemListByCode } from '@/api/form/dict'
import type { FormTemplateVO } from '@/api/form'
import { decodeFields } from '@/utils/formCreate'
import type { Ref } from 'vue'

export interface ListColumn {
  /** 字段 key（与 row.data 的键对应） */
  prop: string
  label: string
  /** 控件类型：input / select / switch / date / datetime / number ... */
  type: string
  width?: number
  /** 字典选项（select / radio / checkbox 且有 dictCode 时） */
  options?: { label: string; value: any }[]
}

export interface SearchField {
  prop: string
  label: string
  type: string
  options?: { label: string; value: any }[]
}

/**
 * 加载模板 schema 并推导动态列表列 / 搜索条件。
 *
 * ⚠️ 约定（见完成情况差异）：后端 FormDataController 的数据接口路径变量为 `formTemplateId`，
 * 语义即「模板 id」（`FormTemplate.id`）；`getTemplate` / `getTemplateSchema` 同样按模板 id 取数。
 * 表单数据动态路由 `/form-data/:id` 携带的也是模板 id，故本 hook 只需模板 id 一个入参，
 * 用它拉取上线版本的 conf / fields 快照。
 *
 * @param templateId 模板 id（Ref，来自 route.params.id）
 */
export function useFormSchema(templateId: Ref<string>) {
  const template = ref<FormTemplateVO>()
  const schema = ref<{ conf: string; fields: string[]; version?: string }>()
  const decodedFields = ref<any[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)
  /** dictCode -> 选项，预加载后供 listColumns / searchFields 同步读取 */
  const dictCache = reactive<Record<string, { label: string; value: any }[]>>({})

  /** 按 dictCode 拉取并缓存表单字典项（itemText/itemValue → label/value） */
  const loadDictOptions = async (dictCode: string) => {
    if (dictCache[dictCode]) return dictCache[dictCode]
    const res = await getDictItemListByCode(dictCode)
    dictCache[dictCode] = (res ?? []).map((i) => ({ label: i.itemText!, value: i.itemValue! }))
    return dictCache[dictCode]
  }

  /** 字段字典编码：优先顶层 dictCode，兼容放在 props 内 */
  const dictCodeOf = (f: any): string | undefined => f.dictCode || f.props?.dictCode

  /** 字段展示标签：form-create rule 用 title，兼容 label / name */
  const labelOf = (f: any): string => f.title || f.label || f.name || f.field

  /** 布局类控件不生成数据列 */
  const NON_DATA_TYPES = [
    'divider', 'desc', 'tabs', 'collapse', 'grid', 'table', 'space', 'card', 'alert', 'text'
  ]
  /** 是否为可展示的业务字段（有 field 且非布局控件；显式 inList === false 才排除） */
  const isDataField = (f: any): boolean =>
    !!f?.field && !NON_DATA_TYPES.includes(f.type) && f.inList !== false

  /** 控件类型归一化，便于列表渲染分支判断 */
  const normalizeType = (type: string): string => {
    const map: Record<string, string> = {
      inputNumber: 'number',
      datePicker: 'date',
      datetimePicker: 'datetime',
      dateTimePicker: 'datetime',
      timePicker: 'time',
      selectMultiple: 'select',
      mselect: 'select',
      multiSelect: 'select',
      radio: 'select',
      checkbox: 'select'
    }
    return map[type] || type
  }

  const getOptions = (f: any): { label: string; value: any }[] | undefined => {
    const code = dictCodeOf(f)
    if (['select', 'radio', 'checkbox', 'selectMultiple'].includes(f.type) && code) {
      return dictCache[code]
    }
    return undefined
  }

  /** 加载模板元信息 + 上线版本 schema */
  const reload = async () => {
    const id = unref(templateId)
    loading.value = true
    error.value = null
    decodedFields.value = []
    try {
      if (!id) {
        error.value = '缺少模板标识（templateId），无法加载 Schema'
        return
      }
      const [tplRes, schemaRes] = await Promise.all([getTemplate(id), getTemplateSchema(id)])
      template.value = tplRes
      const sch = schemaRes
      if (sch?.conf && sch?.fields) {
        schema.value = { conf: sch.conf, fields: sch.fields, version: template.value?.currentVersion ?? undefined }
        decodedFields.value = decodeFields(sch.fields) as any[]
        // 预加载字典字段的 options，保证后续 listColumns / searchFields 同步可渲染
        const dictCodes = decodedFields.value
          .filter((f) => ['select', 'radio', 'checkbox', 'selectMultiple'].includes(f.type) && dictCodeOf(f))
          .map((f) => dictCodeOf(f)!)
        if (dictCodes.length) {
          await Promise.all([...new Set(dictCodes)].map((c) => loadDictOptions(c)))
        }
      }
      // 未上线（currentVersion 为空）给友好提示
      if (template.value && !template.value.currentVersion) {
        error.value = '模板未上线，请先到模板列表发布版本'
      }
    } catch (e: any) {
      const status = e?.response?.status ?? e?.status
      if (status === 403) error.value = '无权限访问该模板'
      else error.value = e?.message || '加载模板失败'
    } finally {
      loading.value = false
    }
  }

  /**
   * 列表动态列：设计器保存的 JSON 中所有业务字段默认都展示
   * （不再依赖 inList；仅显式 inList === false 或布局控件才排除）
   */
  const listColumns = computed<ListColumn[]>(() =>
    decodedFields.value
      .filter((f) => isDataField(f))
      .map((f) => ({
        prop: f.field,
        label: labelOf(f),
        type: normalizeType(f.type),
        width: f.type === 'switch' ? 80 : undefined,
        options: getOptions(f)
      }))
  )

  /** 搜索条件：仍只取显式 inSearch = true 的字段（避免搜索栏默认铺满） */
  const searchFields = computed<SearchField[]>(() =>
    decodedFields.value
      .filter((f) => isDataField(f) && f.inSearch)
      .map((f) => ({
        prop: f.field,
        label: labelOf(f),
        type: normalizeType(f.type),
        options: getOptions(f)
      }))
  )

  onMounted(reload)

  return { template, schema, decodedFields, listColumns, searchFields, loading, error, reload, dictCache }
}
