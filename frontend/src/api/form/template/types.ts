/**
 * 表单设计器 · 模板管理（/dtps/form/template/**）类型定义
 *
 * 字段与说明严格对齐 docs/api-list/表单设计器接口清单.md §1.1 公共数据结构，
 * 命名沿用后端实体名（FormTemplate / FormTemplateVO / FormTemplateVersion ...），
 * 避免前后端字段名二次翻译导致的拼写错误。
 *
 * 注意：后端统一响应已与 yudao 架构对齐（{ code, msg, data }），
 * 前端 axios 拦截器拆包后直接返回业务数据（见 config/axios/index.ts 的 unwrap），
 * 因此 API 层返回业务数据本身（IPage<T> / 实体 / void），调用方直接取数，无 Result 包装。
 */

/** MyBatis-Plus 分页出参（/form/template/list 使用） */
export interface IPage<T> {
  /** 当前页数据 */
  records?: T[]
  /** 总条数 */
  total?: number
  /** 每页条数 */
  size?: number
  /** 当前页码 */
  current?: number
  /** 总页数 */
  pages?: number
}

/** 模板状态：草稿 / 已上线 / 已下线（与后端 FormTemplateStatusEnum 对齐：DRAFT / PUBLISHED / OFFLINE） */
export type FormTemplateStatus = 'DRAFT' | 'PUBLISHED' | 'OFFLINE'

/** 模板版本状态：草稿 / 已发布 / 历史（APPROVING / REJECTED 为免审批改造前遗留值） */
export type FormTemplateVersionStatus = 'DRAFT' | 'PUBLISHED' | 'HISTORY' | 'APPROVING' | 'REJECTED'

/** 版本对比差异类型（后端返回中文） */
export type VersionDiffType = '新增' | '删除' | '修改' | '未变'

/** 审计字段（所有实体继承 FormBaseEntity，只读，由框架自动填充） */
export interface FormBaseEntity {
  /** 创建人 */
  createBy?: string
  /** 创建时间 */
  createTime?: string
  /** 最后修改人 */
  updateBy?: string
  /** 最后修改时间 */
  updateTime?: string
  /** 逻辑删除标记：0 正常 / 1 已删除（查询自动带上 del_flag = 0） */
  delFlag?: number
}

/**
 * 模板本体
 *
 * 用于：`/add` `/edit` 入参 body；`/queryById` `/add` `/edit` `/copy` 出参
 */
export interface FormTemplate extends FormBaseEntity {
  /** 主键，雪花 ID（新增不传 / 编辑必传） */
  id?: string
  /** 模板名称 */
  templateName?: string
  /** 模板编码，全库唯一，新增后不可修改 */
  templateCode?: string
  /** 课题类型：scene 场景库课题 / common 通用（决定表单数据新增前是否弹前置弹框） */
  subjectType?: string
  /** 模板状态，新增默认 DRAFT */
  status?: FormTemplateStatus
  /** 当前上线版本号，如 V1.0；未上线为 null（只读） */
  currentVersion?: string
  /** 前端列表路由（表单数据页） */
  listRoute?: string
  /** 后端新增接口地址 */
  apiAdd?: string
  /** 后端修改接口地址 */
  apiEdit?: string
  /** 后端详情接口地址 */
  apiDetail?: string
  /** 设计器草稿 Schema（JSON 字符串） */
  schemaJson?: string
  /** 模板说明 */
  description?: string
}

/** 模板列表出参 = FormTemplate 全部字段 + 统计与当前用户权限位 */
export interface FormTemplateVO extends FormTemplate {
  /** 版本总数（含草稿与历史） */
  versionCount?: number
  /** 草稿 Schema 字段数（不含 divider / desc 布局控件） */
  fieldCount?: number
  /** 当前用户是否可查看（列表可见 + 表单数据可读） */
  canView?: boolean
  /** 当前用户是否可新增表单数据 */
  canAdd?: boolean
  /** 当前用户是否可编辑 */
  canEdit?: boolean
  /** 当前用户是否可删除 */
  canDelete?: boolean
}

/** 模板列表查询条件 */
export interface FormTemplateQuery {
  /** 模板名称（模糊） */
  templateName?: string
  /** 模板编码（模糊） */
  templateCode?: string
  /** 模板状态（精确）：DRAFT / PUBLISHED / OFFLINE */
  status?: FormTemplateStatus
  /** 课题类型（精确）：scene / common */
  subjectType?: string
  /** 页码，从 1 开始，默认 1 */
  pageNo?: number
  /** 每页条数，默认 10，最大 200 */
  pageSize?: number
}

/** 模板版本 */
export interface FormTemplateVersion extends FormBaseEntity {
  /** 主键 */
  id?: string
  /** 所属模板 id */
  templateId?: string
  /** 所属模板编码（冗余） */
  templateCode?: string
  /** 版本号，如 V0.1 / V1.0 */
  versionNo?: string
  /** 版本状态 */
  status?: FormTemplateVersionStatus
  /** 该版本的表单配置（设计器 conf）JSON 字符串快照 */
  conf?: string
  /** 该版本的表单项数组快照：每个元素是一条表单项的 JSON 字符串 */
  fields?: string[]
  /** 版本变更说明 */
  changeLog?: string
  /** 发布时间（上线版本才有值） */
  publishTime?: string
  /** 发布人 */
  publishBy?: string
}

/** 模板权限（按角色 × 操作） */
export interface FormTemplatePermission extends FormBaseEntity {
  /** 主键（新增时留空由后端生成） */
  id?: string
  /** 所属模板 id（保存时可由 query 参数覆盖） */
  templateId?: string
  /** 角色编码（对应 sys_role.role_code） */
  roleCode?: string
  /** 1 可查看 / 0 否 */
  canView?: number
  /** 1 可新增 / 0 否 */
  canAdd?: number
  /** 1 可编辑 / 0 否 */
  canEdit?: number
  /** 1 可删除 / 0 否 */
  canDelete?: number
}

/** Schema 内联选项 */
export interface SchemaOption {
  /** 显示名 */
  label?: string
  /** 选项值 */
  value?: string | number | boolean
}

/** Schema 显隐联动条件 */
export interface SchemaShowIfCond {
  /** 依赖字段标识 */
  field?: string
  /** 比较符：eq / ne / in / gt / lt / notnull */
  op?: string
  /** 比较值 */
  value?: any
}

/** Schema 显隐联动 */
export interface SchemaShowIf {
  /** 是否启用联动 */
  enable?: boolean
  /** 多条件逻辑关系：AND / OR */
  logic?: 'AND' | 'OR'
  /** 条件列表 */
  conds?: SchemaShowIfCond[]
}

/** Schema 字段校验规则 */
export interface SchemaRules {
  /** 最小长度 */
  minLen?: number
  /** 最大长度 */
  maxLen?: number
  /** 最小值 */
  minVal?: number
  /** 最大值 */
  maxVal?: number
  /** 正则表达式 */
  regex?: string
  /** 校验失败提示语 */
  message?: string
  /** 是否唯一 */
  unique?: boolean
}

/**
 * Schema 字段定义
 *
 * JSON 中主键名序列化为 field，兼容别名 key
 */
export interface SchemaField {
  /** 字段标识 / 数据列名，模板内唯一；小写字母开头、驼峰、≤ 40 字符 */
  field?: string
  /** 字段标识别名（兼容旧数据） */
  key?: string
  /** 显示名 */
  label?: string
  /** 控件类型：input / textarea / number / date / datetime / select / radio / checkbox /
   * switch / upload / divider / desc 等；divider、desc 为布局控件 */
  type?: string
  /** 是否必填 */
  required?: boolean
  /** 是否在列表页展示（动态列来源） */
  inList?: boolean
  /** 是否作为列表筛选项 */
  inSearch?: boolean
  /** 是否只读 */
  readonly?: boolean
  /** 是否禁用（字段「删除」只做标记，物理数据不丢） */
  disabled?: boolean
  /** 栅格宽度，缺省 12 */
  span?: number
  /** 占位提示 */
  placeholder?: string
  /** 默认值，支持 $today / $user / $dept */
  defaultValue?: any
  /** 选项来源字典编码（用于引用溯源） */
  dictCode?: string
  /** 内联选项 */
  options?: SchemaOption[]
  /** 控件私有属性：input→maxlen/unit、textarea→rows、number→min/max/precision、
   * calc→formula、desc→content、divider→position、select→dsType(static/dict)/dsRef、help */
  props?: Record<string, any>
  /** 显隐联动 */
  showIf?: SchemaShowIf
  /** 校验规则 */
  rules?: SchemaRules
}

/**
 * 设计器 Schema（草稿 / 版本快照）—— 对齐 BPM 动态表单契约
 *
 * 后端 `FormSchema`（origin/dev 4e99fd3，hulei2，2026-10-16）只由三个字段承载全部设计内容，
 * 设计器原文「原样存、原样回带」，后端不做二次加工：
 *
 * - `conf`：form-create 的 option（表单配置）序列化 JSON 字符串，**必填**（@NotNull）
 * - `fields`：form-create 的 rule 数组，每个元素是一条 rule 的 JSON 字符串，**必填**（@NotNull）
 * - `name`：表单名称，仅回显用（模板名以模板本体为准）
 *
 * 表单级设置（labelWidth / labelPosition / size）不再单独建模，已由前端放进 `conf`。
 * 列表列 / 必填校验 / 显隐联动 / 版本 diff 需要的结构化字段，由后端 `FormSchemaConverter`
 * 运行时解析 conf / fields 得到，前端在此只负责原样存取。
 */
export interface FormSchema {
  /** 表单名称（仅回显；模板名以模板本体为准） */
  name?: string
  /** 表单配置 JSON 字符串（form-create option 序列化），必填 */
  conf?: string
  /** 表单项数组：每个元素是 form-create rule 的 JSON 字符串，必填 */
  fields?: string[]
}

/** 版本对比差异项 */
export interface VersionDiffVO {
  /** 字段 key */
  fieldKey?: string
  /** 字段显示名（取新版本，无则取旧版本） */
  fieldLabel?: string
  /** 差异类型：新增 / 删除 / 修改 / 未变 */
  diffType?: VersionDiffType
  /** 旧版本字段描述（新增时为 null） */
  beforeDesc?: string
  /** 新版本字段描述（删除时为 null） */
  afterDesc?: string
}

/** 发布版本入参 */
export interface VersionPublishReq {
  /** 必须且只能一个版本 id */
  versionIds?: string[]
  /** 发布说明，写入版本记录 */
  changeLog?: string
}

/** 生成版本入参 */
export interface VersionCreateReq {
  /** 模板 id */
  templateId?: string
  /** 变更说明 */
  changeLog?: string
}

/** 地址连通测试结果（UrlProbeUtil.Result） */
export interface UrlProbeResult {
  /** 是否可达 */
  reachable?: boolean
  /** HTTP 状态码；异常时 -1 */
  status?: number
  /** 耗时 ms */
  costMs?: number
  /** 实际探测的地址（相对路径已按当前服务来源补全） */
  targetUrl?: string
  /** 结论，如「可达，HTTP 200」/「不可达：ConnectException - ...」 */
  message?: string
}
