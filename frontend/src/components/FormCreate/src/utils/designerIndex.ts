/**
 * 表单设计器画布组件序号（白名单驱动，配合 index.scss 的显示样式）：
 *
 * - 只有「可录入组件」（基础组件、子表单等）会被挂上 fc-index-on 类，
 *   序号文本写入其 --fc-index 变量；辅助组件（aide）/ 布局组件（layout）
 *   及 inside 容器包装层不加类 → 不显示序号；
 * - 组件项的规则未挂载完成（__rule__ 缺失）期间一律不显示序号，
 *   并延后一帧重试，就绪后再统一显示 —— 从根本上避免
 *   「先闪现序号、随后消失」的问题；
 * - 拖拽排序时 class / style 随 DOM 节点一起移动，序号即时正确；
 *   MutationObserver 会在画布变化（拖入 / 删除 / 拖拽排序 / 草稿回显）后幂等重算。
 *
 * 不修改 @form-create/designer 源码（node_modules），全部在项目侧完成。
 */

/** 可编号组件的标记类（显示样式见 index.scss） */
const INDEX_CLASS = 'fc-index-on'

/** 存放序号文本的 CSS 变量名（如 "2. "） */
const INDEX_VAR = '--fc-index'

/**
 * 不参与编号的组件分组（对应 @form-create/designer 菜单分组 key）：
 * - aide：辅助组件（提示、按钮、文字、标题、HTML、分割线、标签、图片）
 * - layout：布局组件（栅格布局、表格布局、标签页、间距、卡片、折叠面板等）
 */
const EXCLUDED_MENUS = ['aide', 'layout']

/**
 * 判断一个组件项（._fd-drag-tool）是否跳过编号。
 * 返回 undefined 表示规则尚未挂载（__rule__ 缺失），需延后重试。
 */
const isSkipTool = (tool: HTMLElement): boolean | undefined => {
  // form-create 渲染时会把规则挂在组件根元素上（core/render.js: vn.el.__rule__ = ctx.rule），
  // DragTool 组件的根元素即 `._fd-drag-tool`，其 __rule__ 为 DragTool 包装规则
  const rule: any = (tool as any).__rule__
  if (!rule) return undefined
  // DragTool 包装的真正组件规则是 children 中的规则对象（取第一个带 _menu 的，
  // 防止 text / alert 等静态文本组件的 children[0] 为字符串）；
  // inside 布局容器（栅格列/标签页/折叠面板）的包装层 children 中是 DragBox
  const children: any[] = Array.isArray(rule.children) ? rule.children : []
  let field =
    children.find((c) => c && typeof c === 'object' && c._menu) ??
    children.find((c) => c && typeof c === 'object') ??
    rule
  if (field.type === 'DragBox') return true
  const menu = field._menu?.menu
  return !!menu && EXCLUDED_MENUS.includes(menu)
}

/** 清除组件项上的序号标记 */
const clearIndex = (tool: HTMLElement) => {
  tool.classList.remove(INDEX_CLASS)
  tool.style.removeProperty(INDEX_VAR)
}

/**
 * 重算一个画布内所有组件项的序号（幂等）。
 * 返回 true 表示存在规则尚未挂载的组件项，需要延后重试。
 */
const applyCanvas = (canvas: HTMLElement): boolean => {
  let pending = false
  let seq = 0
  canvas.querySelectorAll<HTMLElement>('._fd-drag-tool').forEach((tool) => {
    const skip = isSkipTool(tool)
    if (skip === undefined) {
      // 规则未挂载：先不显示序号（避免辅助/布局组件闪现），待重试
      pending = true
      clearIndex(tool)
      return
    }
    if (skip) {
      clearIndex(tool)
      return
    }
    seq++
    tool.classList.add(INDEX_CLASS)
    tool.style.setProperty(INDEX_VAR, `"${seq}. "`)
  })
  return pending
}

/** 启动画布序号（全局仅安装一次）；显示样式依赖 index.scss */
export const setupDesignerComponentIndex = () => {
  if (typeof window === 'undefined' || (window as any).__fcDesignerIndexObserver) return
  let rafId = 0
  let retries = 0
  const run = () => {
    rafId = 0
    let pending = false
    document.querySelectorAll<HTMLElement>('._fc-m-drag').forEach((canvas) => {
      if (applyCanvas(canvas)) pending = true
    })
    // 存在规则未挂载（__rule__ 缺失）的组件项时继续延后一帧重试（有上限），
    // 期间一律不显示序号，避免辅助/布局组件闪现序号
    if (pending && retries < 60) {
      retries++
      rafId = requestAnimationFrame(run)
    } else {
      retries = 0
    }
  }
  const schedule = () => {
    if (rafId) return
    rafId = requestAnimationFrame(run)
  }
  const observer = new MutationObserver(schedule)
  observer.observe(document.body, { childList: true, subtree: true })
  ;(window as any).__fcDesignerIndexObserver = observer
}
