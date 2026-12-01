import { Layout } from '@/utils/routerHelper'

const { t } = useI18n()

/**
 * 表单设计器 · 模板管理 静态路由
 *
 * 对齐 docs/form-designer/01-模板管理任务规划.md 任务 1.2。
 *
 * 说明：
 * 1. 页面文件用固定名 index.vue，不用 [templateCode].vue —— Vite / fast-glob 会把
 *    文件名中的 [] 当作字符类通配符，导致动态 import 解析失败。
 * 2. compare 路由的 :left / :right 传的是**版本 id**（对应 version/diff 的
 *    versionIdA / versionIdB），不是版本号；版本号展示在页面内自行换算。
 * 3. 列表页 index 未设 hidden，作为开发期入口；后端菜单配好之后可给 meta 加
 *    hidden: true，改为完全由后端菜单驱动。
 * 4. 标题统一走 i18n（router.*），中英文切换后菜单与标签页同步更新。
 */
const formDesignerRouter: AppRouteRecordRaw[] = [  {
    path: '/form-designer',
    component: Layout,
    name: 'FormDesigner',
    meta: {
      hidden: true
    },
    children: [
      {
        path: 'index',
        component: () => import('@/views/form-designer/index.vue'),
        name: 'FormDesignerTemplateList',
        meta: {
          title: t('router.templateList'),
          icon: 'ep:files',
          noCache: true
        }
      },
      {
        // 动态参数 = 模板 id：草稿 get/save schema、版本管理等后端接口都按 id 取数
        path: 'design/:id',
        component: () => import('@/views/form-designer/design/index.vue'),
        name: 'FormDesignerDesign',
        meta: {
          hidden: true,
          canTo: true,
          noCache: true,
          title: t('router.designForm'),
          activeMenu: '/form-designer/index'
        }
      },
      {
        // 同上：版本相关接口入参是 templateId，故路由传 id
        path: 'version/:id',
        component: () => import('@/views/form-designer/version/index.vue'),
        name: 'FormDesignerVersion',
        meta: {
          hidden: true,
          canTo: true,
          noCache: true,
          title: t('router.versionManage'),
          activeMenu: '/form-designer/index'
        }
      },
      {
        path: 'compare/:templateCode/:left/:right',
        component: () => import('@/views/form-designer/compare/index.vue'),
        name: 'FormDesignerVersionCompare',
        meta: {
          hidden: true,
          canTo: true,
          noCache: true,
          title: t('router.versionDiff'),
          activeMenu: '/form-designer/index'
        }
      }
    ]
  },
  {
    path: '/form-data',
    component: Layout,
    name: 'FormData',
    meta: {
      hidden: true
    },
    children: [
      {
        // 统一动态路由：动态参数就是模板 id（FormTemplate.id）
        // 页面文件用 index.vue，不用 [id].vue —— Vite / fast-glob 会把 [] 当通配符
        path: ':id',
        component: () => import('@/views/form-designer/data/index.vue'),
        name: 'FormDataList',
        meta: {
          hidden: true,
          canTo: true,
          noCache: true,
          title: t('router.formData'),
          activeMenu: '/form-designer/index'
        }
      },
      {
        // 表单数据行页面（新增 / 编辑 / 详情 / 变更）改为独立路由页，替代原弹框；
        // 路由按模板 id 动态生成，一个流程模型对应一个表单模板，便于 BPM「业务表单」接入：
        //   formCustomCreatePath = /form-data/{模板id}/create
        //   formCustomViewPath  = form-designer/data/form/index（通用组件，按 route 参数渲染）
        path: ':id/create',
        component: () => import('@/views/form-designer/data/form/index.vue'),
        name: 'FormDataCreate',
        meta: { hidden: true, canTo: true, noCache: true, title: t('router.dataCreate'), activeMenu: '/form-data/:id' }
      },
      {
        path: ':id/edit/:dataId',
        component: () => import('@/views/form-designer/data/form/index.vue'),
        name: 'FormDataEdit',
        meta: { hidden: true, canTo: true, noCache: true, title: t('router.dataEdit'), activeMenu: '/form-data/:id' }
      },
      {
        path: ':id/detail/:dataId',
        component: () => import('@/views/form-designer/data/form/index.vue'),
        name: 'FormDataDetail',
        meta: { hidden: true, canTo: true, noCache: true, title: t('router.dataDetail'), activeMenu: '/form-data/:id' }
      },
      {
        path: ':id/change/:dataId',
        component: () => import('@/views/form-designer/data/form/index.vue'),
        name: 'FormDataChange',
        meta: { hidden: true, canTo: true, noCache: true, title: t('router.dataChange'), activeMenu: '/form-data/:id' }
      }
    ]
  },
  {
    // 表单设计器 · 数据字典（/dtps/form/dict/**）：与系统字典完全独立
    // 页面文件用 index.vue（任务 3.3 实现；不用 [xxx].vue，避免 Vite 通配符解析问题）
    // 标题暂用中文硬编码，i18n 暂缓（见 01 规划 §1.17 暂缓，与其他 form-designer 路由保持一致）
    path: '/form-dict',
    component: Layout,
    name: 'FormDesignerDict',
    meta: {
      hidden: true
    },
    children: [
      {
        path: 'index',
        component: () => import('@/views/form-designer/dict/index.vue'),
        name: 'FormDesignerDictList',
        meta: {
          title: t('router.formDict'),
          icon: 'ep:notebook',
          noCache: true
        }
      }
    ]
  },
  {
    // 业务人员填写表单入口：只展示已发布（上线）的模板，点击等同于表单数据页「新增」
    // 菜单：由后端「系统管理 → 菜单管理」配置（组件路径 form-designer/fill/index，路由地址 /form-fill）
    path: '/form-fill',
    component: Layout,
    name: 'FormDataFillRoot',
    meta: {
      hidden: true
    },
    children: [
      {
        path: 'index',
        component: () => import('@/views/form-designer/fill/index.vue'),
        name: 'FormDataFill',
        meta: {
          title: t('router.formFill'),
          icon: 'ep:edit-pen',
          noCache: true
        }
      }
    ]
  }
]

export default formDesignerRouter
