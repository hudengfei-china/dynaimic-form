import type { App } from 'vue'
import { defineAsyncComponent } from 'vue'

// ======================= 性能优化说明 =======================
//
// 本文件负责 form-create 全家桶的「按需」注册，避免把设计器 + 渲染器 + 富文本
// 全部拉进首屏（原来三者合计约 793KB gzip，见 docs/13-前端性能体检报告.md）。
//
// 拆成两层：
// 1. setupFormCreate(app)：同步、极轻量。只注册富文本编辑器（异步组件），
//    不再 import @form-create/element-ui / @form-create/designer。
// 2. ensureFormCreate()：懒加载。真正 import 渲染器 + 自定义组件并 app.use，
//    由路由守卫在进入 /form-designer /form-data /form-fill /bpm /infra/build 前触发。
// 3. ensureFormCreateDesigner()：懒加载设计器 @form-create/designer，
//    仅在 <fc-designer> 页面进入前触发。
// =======================

// 富文本编辑器按需加载：wangeditor 及其 CSS 体积大（207KB gzip），只在真正使用
// <Editor> 的页面（邮件模板 / 通知公告 / 设计器富文本控件等）进入时才拉取。
// 用 defineAsyncComponent 包装，注册名保持 'Editor'，对既有 <Editor> 用法无感。
const AsyncEditor = defineAsyncComponent(() => import('@/components/Editor'))

// 模块级 app 引用与懒加载状态（幂等，避免重复注册）
let appInstance: App<Element> | null = null
let formCreateLoading: Promise<void> | null = null
let designerLoading: Promise<void> | null = null

/**
 * 按需加载并注册 form-create 渲染器 + 自定义组件（约 265KB gzip）。
 * 在进入任何使用 <form-create> 标签的路由前调用。
 */
export const ensureFormCreate = (): Promise<void> => {
  if (!appInstance) return Promise.resolve()
  if (!formCreateLoading) {
    formCreateLoading = import('./setup').then(({ setupFormCreateCore }) => {
      setupFormCreateCore(appInstance!)
    })
  }
  return formCreateLoading
}

/**
 * 按需加载并注册 @form-create/designer（约 320KB gzip）。
 * 仅在 form-designer/design、bpm/form/editor、infra/build 三个 <fc-designer> 页面进入前调用。
 */
export const ensureFormCreateDesigner = (): Promise<void> => {
  if (!appInstance) return Promise.resolve()
  if (!designerLoading) {
    designerLoading = import('@form-create/designer').then(({ default: FcDesigner }) => {
      appInstance!.use(FcDesigner)
    })
  }
  return designerLoading
}

/**
 * 同步注册：只挂富文本异步组件，不碰 form-create 全家桶。
 * main.ts 在启动时调用，首屏不再下载渲染器 / 设计器。
 */
export const setupFormCreate = (app: App<Element>) => {
  appInstance = app
  app.component('Editor', AsyncEditor)
}
