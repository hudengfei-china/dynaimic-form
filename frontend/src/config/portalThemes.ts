import type { PortalTheme } from '@/types/portalTheme'

export const DEFAULT_PORTAL_THEME_ID = 'default'

/** 内置门户主题；后续可由后端配置下发表替换 */
export const PORTAL_THEMES: PortalTheme[] = [
  {
    id: 'default',
    nameKey: 'setting.portalTheme.default',
    layout: 'sidebar-nav',
    isDark: false,
    theme: {
      elColorPrimary: '#3868f0',
      leftMenuBorderColor: 'inherit',
      leftMenuBgColor: '#001529',
      leftMenuBgLightColor: '#0f2438',
      leftMenuBgActiveColor: 'var(--el-color-primary)',
      leftMenuCollapseBgActiveColor: 'var(--el-color-primary)',
      leftMenuTextColor: '#bfcbd9',
      leftMenuTextActiveColor: '#fff',
      logoTitleTextColor: '#fff',
      logoBorderColor: 'inherit',
      topHeaderBgColor: '#fff',
      topHeaderTextColor: 'inherit',
      topHeaderHoverColor: '#f6f6f6',
      topToolBorderColor: '#eee'
    },
    cssVariables: {
      '--app-content-bg-color': '#f5f7fa',
      '--app-content-padding': '16px'
    },
    featureOverrides: {
      tagsView: true,
      breadcrumb: true,
      footer: true,
      fixedHeader: true
    }
  },
  {
    id: 'portal-blue',
    nameKey: 'setting.portalTheme.portalBlue',
    layout: 'header-nav',
    isDark: false,
    theme: {
      elColorPrimary: '#1d6fe3',
      leftMenuBorderColor: 'inherit',
      leftMenuBgColor: '#f4f8ff',
      leftMenuBgLightColor: '#e8f1ff',
      leftMenuBgActiveColor: 'var(--el-color-primary)',
      leftMenuCollapseBgActiveColor: 'var(--el-color-primary)',
      leftMenuTextColor: '#334155',
      leftMenuTextActiveColor: '#fff',
      logoTitleTextColor: '#1d6fe3',
      logoBorderColor: '#dbeafe',
      topHeaderBgColor: '#1d4ed8',
      topHeaderTextColor: '#fff',
      topHeaderHoverColor: '#2563eb',
      topToolBorderColor: '#1e40af'
    },
    cssVariables: {
      '--app-content-bg-color': '#eef4ff',
      '--app-content-padding': '20px',
      '--top-header-height': '56px'
    },
    featureOverrides: {
      tagsView: false,
      breadcrumb: true,
      footer: false,
      fixedHeader: true
    }
  }
]

export const getPortalTheme = (id?: string): PortalTheme =>
  PORTAL_THEMES.find((item) => item.id === id) ??
  PORTAL_THEMES.find((item) => item.id === DEFAULT_PORTAL_THEME_ID)!
