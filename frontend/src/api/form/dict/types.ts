/**
 * 表单设计器 · 表单数据字典（/dtps/form/dict/**）类型定义
 *
 * 字段与说明严格对齐 docs/api-list/表单设计器接口清单.md §3 与后端
 * FormDictController / VO（FormDict / FormDictVO / FormDictItemVO / DictUsageVO / FormDictQuery / FormDictItemQuery）。
 *
 * 命名沿用后端实体名，避免前后端字段名二次翻译：
 * - 字典用 dictCode / dictName（不是 code / name）；
 * - 字典项用 itemText / itemValue（不是 name / value）；
 * - 字典 status：0 启用 / 1 停用；字典项 status：1 启用 / 0 不启用（语义相反）。
 *
 * 2026-10-19 后端「完善」（见联调问题 3）：FormDictItem 去掉 `itemColor` 字段（原型 V1.3 字典项不含颜色）。
 *
 * 后端统一响应已与 yudao 架构对齐（{ code, msg, data }），拦截器拆包后
 * API 层直接返回业务数据（与 template API 一致）。
 */


/** 字典（实体，/queryById、/queryByCode 出参） */
export interface FormDict {
  id?: string
  /** 字典名称 */
  dictName?: string
  /** 字典编码（唯一） */
  dictCode?: string
  /** 描述 */
  description?: string
  /** 0 启用 / 1 停用（与字典项语义相反） */
  status?: number
  createBy?: string
  createTime?: string
  updateBy?: string
  updateTime?: string
}

/** 字典列表行 = FormDict + 派生统计（/list 出参，继承 FormDict） */
export interface FormDictVO extends FormDict {
  /** 字典项总数 */
  itemCount?: number
  /** 启用中的字典项数（status = 1） */
  enabledItemCount?: number
  /** 引用该字典的模板数，> 0 时禁止改编码与删除 */
  usedTemplateCount?: number
}

/** 字典项（/item/** 出参与入参） */
export interface FormDictItemVO {
  id?: string
  /** 所属字典 id */
  dictId?: string
  /** 字典项文本 */
  itemText?: string
  /** 字典项值 */
  itemValue?: string
  description?: string
  /** 排序 */
  sortOrder?: number
  /** 1 启用 / 0 不启用（与字典语义相反） */
  status?: number
  createBy?: string
  createTime?: string
  updateBy?: string
  updateTime?: string
}

/** 引用情况（/usage、/item/usage 出参） */
export interface DictUsageVO {
  templateId?: string
  templateCode?: string
  templateName?: string
  /** 引用位置：草稿 / 版本 V1.0 */
  location?: string
  /** 引用了该字典的字段 key 列表 */
  fieldKeys?: string[]
}

/** 字典列表查询条件（/list 入参，含公共分页 pageNo/pageSize） */
export interface FormDictQuery {
  pageNo?: number
  pageSize?: number
  /** 字典名称（模糊匹配） */
  dictName?: string
  /** 字典编码（模糊匹配） */
  dictCode?: string
}

/** 字典项列表查询条件（/item/page 入参，继承公共分页 pageNo/pageSize） */
export interface FormDictItemQuery {
  pageNo?: number
  pageSize?: number
  /** 所属字典 id（必填） */
  dictId?: string
  /** 名称（模糊匹配字典项文本） */
  itemText?: string
  /** 状态：1 启用 / 0 不启用；为空表示不过滤 */
  status?: number
}
