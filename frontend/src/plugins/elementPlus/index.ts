import type { App } from 'vue'
// 需要全局引入一些组件，如ElScrollbar，不然一些下拉项样式有问题
import { ElLoading, ElScrollbar, ElButton, ElTableColumn } from 'element-plus'

const plugins = [ElLoading]

const components = [ElScrollbar, ElButton]

/**
 * 表格列长文本统一溢出提示：把 showOverflowTooltip 默认值设为 true，
 * 由 Element Plus 内部处理单行省略 + hover tooltip，无需逐列手写。
 * 说明：不额外对 .el-table .cell 强制 white-space: nowrap，避免破坏富文本预览、
 * 长说明等需要换行的列；组件级默认值已能覆盖常规场景。
 */
const setupTableColumnDefaults = () => {
  const columnProps = ElTableColumn.props as Record<string, any> | undefined
  if (columnProps?.showOverflowTooltip) {
    columnProps.showOverflowTooltip.default = true
  }
}

export const setupElementPlus = (app: App<Element>) => {
  plugins.forEach((plugin) => {
    app.use(plugin)
  })

  components.forEach((component) => {
    app.component(component.name!, component)
  })

  setupTableColumnDefaults()
}
