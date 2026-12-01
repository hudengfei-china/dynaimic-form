/**
 * 表单设计器 API 统一出口
 *
 * 按子模块聚合：模板管理（template）/ 表单数据（data）/ 表单数据字典（dict）。
 * 页面统一 `import { xxx } from '@/api/form'`。
 */

export * from './template'
export * from './template/types'
