import type { LayoutType, VbenLayoutType } from './layout'
import type { ThemeTypes } from './theme'

/** 门户主题预设 */
export interface PortalTheme {
  /** 唯一标识，持久化到 CACHE_KEY.PORTAL_THEME */
  id: string
  /** i18n key，例如 setting.portalTheme.default */
  nameKey: string
  /** 主题应用的布局，经 normalizeLayout 归一化 */
  layout: VbenLayoutType | LayoutType
  /** 复用现有主题色字段 */
  theme: Partial<ThemeTypes>
  /** 额外的布局 CSS 变量 */
  cssVariables?: Record<string, string>
  /** 是否暗色 */
  isDark?: boolean
  /** 界面开关覆盖 */
  featureOverrides?: Partial<{
    tagsView: boolean
    breadcrumb: boolean
    footer: boolean
    fixedHeader: boolean
  }>
}
