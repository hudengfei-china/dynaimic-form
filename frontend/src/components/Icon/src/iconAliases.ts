import * as ElementPlusIconsVue from '@element-plus/icons-vue'

/** 非 ep: 图标到 Element Plus 图标的本地映射，移除 Iconify 后不再请求外部图标服务 */
const ICON_ALIASES: Record<string, string> = {
  'emojione-monotone:sun': 'Sunny',
  'emojione-monotone:crescent-moon': 'Moon',
  'mdi:format-size': 'Sort',
  'ant-design:cloud-upload-outlined': 'UploadFilled',
  'ant-design:wechat-filled': 'ChatDotRound',
  'ant-design:dingtalk-circle-filled': 'Message',
  'ant-design:github-filled': 'Link',
  'ant-design:alipay-circle-filled': 'Wallet',
  'ant-design:mobile': 'Cellphone',
  'ant-design:upload-outlined': 'UploadFilled',
  'ant-design:reload-outlined': 'Refresh',
  'ant-design:rotate-left-outlined': 'RefreshLeft',
  'ant-design:rotate-right-outlined': 'RefreshRight',
  'ant-design:zoom-in-outlined': 'ZoomIn',
  'ant-design:zoom-out-outlined': 'ZoomOut',
  'carbon:tree-view-alt': 'Menu',
  'icon-park-outline:peoples': 'UserFilled',
  'icon-park-outline:mall-bag': 'ShoppingBag',
  'icon-park:new-lark': 'Message',
  'icon-park:income': 'Money',
  'icon-park:income-one': 'TrendCharts',
  'clarity:contract-line': 'Document',
  'system-uicons:contacts': 'UserFilled',
  'ion:language-sharp': 'Link',
  'ion:home-outline': 'House',
  'simple-icons:springboot': 'Star',
  'simple-icons:erpnext': 'Grid',
  'simple-icons:civicrm': 'User',
  'material-symbols:cloud-outline': 'Cloudy',
  'devicon:antdesign': 'Star',
  'tabler:ai': 'MagicStick',
  'fa-solid:hdd': 'Monitor',
  'fa-solid:times-circle': 'CircleClose',
  'fa:share-square-o': 'Promotion',
  'fa:mail-reply': 'Back',
  'fa:sort-amount-desc': 'Sort',
  'fa:plus': 'Plus',
  'fa:align-left': 'Menu'
}

const toPascalCase = (name: string): string =>
  name
    .split('-')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join('')

export const FALLBACK_ICON = ElementPlusIconsVue.QuestionFilled

export const resolveIconComponent = (icon?: string) => {
  if (!icon) return undefined

  let componentName: string | undefined
  if (icon.startsWith('ep:')) {
    componentName = toPascalCase(icon.slice('ep:'.length))
  } else {
    componentName = ICON_ALIASES[icon]
  }

  if (!componentName) return undefined
  return (ElementPlusIconsVue as Record<string, any>)[componentName]
}
