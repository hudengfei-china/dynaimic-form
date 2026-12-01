/**
 * 表单设计器 · 表单数据 类型定义（/form/data/{formTemplateId}/**）
 *
 * 字段严格对齐后端 VO（见 `dfcv-dtps-form-biz/.../form/vo/FormData*.java` 与
 * `docs/api-list/表单设计器接口清单.md` §2.2）。
 * 注意：规划 `02-表单数据任务规划.md` §2.1 提示词里的类型（如 `FormDataPageVO` 写成
 * `{ list, total }`、`FormDataVersionVO` 写成 `operationType/operator/changeSummary` 等）
 * 与后端实际不符，本文件以真实后端契约为准（差异见完成清单）。
 */

/** 设计器字段定义（对应后端 SchemaField；精简常用字段，避免强耦合全量结构） */
export interface SchemaField {
  field: string
  label?: string
  type?: string
  inList?: boolean
  inSearch?: boolean
  props?: Record<string, any>
  [key: string]: any
}

/** 数据行实体（/add /update 出参；前端主要消费其中的 id） */
export interface FormData {
  id?: string
  formCode?: string
  formVersion?: string
  dataJson?: string
  createBy?: string
  createTime?: string
  updateBy?: string
  updateTime?: string
}

/** 数据分页结果（动态列 + 动态行），对应后端 `FormDataPageVO` */
export interface FormDataPageVO {
  formTemplateId?: string
  formCode?: string
  /** 当前上线版本 ID：列定义按这份版本解析 */
  currentVersionId?: string
  currentVersion?: string
  columns?: SchemaField[]
  rows?: FormDataPageRow[]
  total: number
  pageNo: number
  pageSize: number
  /** 课题类型：scene 场景库课题 / common 通用 */
  subjectType?: string
  /** 前置信息字段定义（场景库课题 5 项；通用为空列表）。已拼在 columns 最前，分组表头按它取 */
  metaFields?: SchemaField[]
}

/** 分页中的单行数据，对应后端 `FormDataPageVO.Row` */
export interface FormDataPageRow {
  id?: string
  formTemplateId?: string
  formVersion?: string
  /** 当前生效的数据版本号（form_data_version.ver_no） */
  dataVerNo?: number
  /** 数据本体：键 = Schema 字段 key */
  data?: Record<string, any>
  /**
   * 显示文案（键 = 字段 key，值 = 中文文案）：只含字典控件与带内联 options 的字段，
   * 多值按「、」连接。优先取该行当前版本快照冻结的 labels，存量快照按列定义现算。
   * 列表展示时优先取此值，缺失时回退 data 的原值。
   */
  labels?: Record<string, string>
  /** 审批状态：SAVED / APPROVING / APPROVED / REJECTED */
  approvalStatus?: string
  approvalRemark?: string
  createBy?: string
  createTime?: string
}

/** 数据行详情（查看 / 编辑弹窗数据源），对应后端 `FormDataDetailVO` */
export interface FormDataDetailVO {
  id?: string
  formTemplateId?: string
  formCode?: string
  formVersion?: string
  dataVerNo?: number
  currentVersion?: string
  columns?: SchemaField[]
  data?: Record<string, any>
  /** 显示文案快照：{字段key: 翻译后的文案}，与 data 同刻冻结；存量版本为空 Map */
  labels?: Record<string, string>
  createBy?: string
  createTime?: string
  updateBy?: string
  updateTime?: string
  /** 课题类型：scene 场景库课题 / common 通用。scene 时 data 里带 5 个前置信息键 */
  subjectType?: string
  /** 前置信息字段定义（场景库课题 5 项；通用为空列表）。已拼在 columns 最前，分组展示按它取 */
  metaFields?: SchemaField[]
  approvalStatus?: string
  approvalRemark?: string
  processInstanceId?: string
}

/** 数据行版本快照（行级版本列表出参），对应后端 `FormDataVersion` */
export interface FormDataVersion {
  id?: string
  dataId?: string
  formTemplateId?: string
  formCode?: string
  /** 行级版本号，按 dataId 从 1 递增（注意后端是 Integer，非规划里的字符串 versionNo） */
  verNo?: number
  /** 变更类型：新增 / 修改 / 变更（中文，非规划里的 CREATE/UPDATE/DELETE 枚举） */
  changeType?: string
  /** 完整数据快照 JSON 字符串（对应规划里的 dataSnapshot，类型与命名均不同） */
  snapshotJson?: string
  approveStatus?: string
  approvalRemark?: string
  processInstanceId?: string
  submitBy?: string
  submitTime?: string
  approveBy?: string
  approveTime?: string
  createBy?: string
  createTime?: string
}

/** 行级版本对比矩阵，对应后端 `FormDataDiffVO` */
export interface FormDataDiffVO {
  versions?: FormDataDiffVersionMeta[]
  rows?: FormDataDiffRow[]
}

/** 参与对比的版本元信息 */
export interface FormDataDiffVersionMeta {
  id?: string
  verNo?: number
  changeType?: string
  createBy?: string
  createTime?: string
}

/** 单字段对比行 */
export interface FormDataDiffRow {
  key?: string
  label?: string
  /** 各版本的值，与 versions 顺序一一对应 */
  values?: string[]
  /** 是否存在差异 */
  changed?: boolean
}

/** 数据行与行之间的字段对比结果，对应后端 `FormDataCompareVO` */
export interface FormDataCompareVO {
  formTemplateId?: string
  formCode?: string
  currentVersionId?: string
  currentVersion?: string
  /** 课题类型：scene / common */
  subjectType?: string
  /** 前置信息字段定义（场景库课题 5 项；通用为空） */
  metaFields?: SchemaField[]
  /** 参与对比的字段定义：前置信息 + 上线版本 Schema 全部数据字段 */
  columns?: SchemaField[]
  /** 参与对比的数据行元信息（顺序即矩阵列顺序） */
  datas?: FormDataCompareMeta[]
  /** 按字段逐行对比结果 */
  rows?: FormDataCompareRow[]
  /** 参与对比的字段总数 */
  totalFields?: number
  /** 存在差异的字段数 */
  diffFields?: number
}

/** 参与对比的一条数据行（矩阵的一列） */
export interface FormDataCompareMeta {
  /** 勾选序号，从 1 开始 */
  index?: number
  id?: string
  /** 列头标题：场景库课题取前置信息「场景名称」，其余取「数据 #序号」 */
  title?: string
  dataVersionId?: string
  dataVerNo?: number
  formVersion?: string
  approvalStatus?: string
  createBy?: string
  createTime?: string
  /** 前置信息键值（通用为空 Map） */
  meta?: Record<string, any>
}

/** 单个字段的跨行对比结果 */
export interface FormDataCompareRow {
  key?: string
  label?: string
  /** 分组名：前置信息为「场景信息」 */
  group?: string
  /** 是否为前置信息字段 */
  meta?: boolean
  /** 各数据行的值（与 datas 顺序一一对应），字典/选项字段已是中文文案 */
  values?: string[]
  /** 逐格差异标记（与 values 一一对应）：true = 该格需标红 */
  diffFlags?: boolean[]
  /** 是否存在差异 */
  changed?: boolean
}

/** 分页查询条件（后端 FormDataQuery extends PageParam，pageNo/pageSize 由父类提供） */
export interface FormDataQuery {
  keyword?: string
  formVersion?: string
  approvalStatus?: string
  pageNo?: number
  pageSize?: number
}
