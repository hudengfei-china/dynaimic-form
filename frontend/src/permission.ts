import router from './router'
import type { RouteRecordRaw } from 'vue-router'
import { isRelogin } from '@/config/axios/service'
import { getAccessToken } from '@/utils/auth'
import { useTitle } from '@/hooks/web/useTitle'
import { useNProgress } from '@/hooks/web/useNProgress'
import { usePageLoading } from '@/hooks/web/usePageLoading'
import { useDictStoreWithOut } from '@/store/modules/dict'
import { useUserStoreWithOut } from '@/store/modules/user'
import { usePermissionStoreWithOut } from '@/store/modules/permission'
import { parseRouteLocation } from '@/utils/routeParams'
import { ensureFormCreate, ensureFormCreateDesigner } from '@/plugins/formCreate'

const { start, done } = useNProgress()

const { loadStart, loadDone } = usePageLoading()

// 使用 <form-create> 渲染器的路由前缀：进入前按需加载 @form-create/element-ui（避免首屏下载 265KB）
const FORM_CREATE_PATHS = [
  '/form-designer',
  '/form-data',
  '/form-fill',
  '/bpm',
  '/infra/build'
]

// 使用 <fc-designer> 设计器的路由前缀：进入前按需加载 @form-create/designer（约 320KB）
const FORM_CREATE_DESIGNER_PATHS = [
  '/form-designer/design',
  '/bpm/form/editor',
  '/infra/build'
]

// 路由不重定向白名单
const whiteList = [
  '/login',
  '/social-login',
  '/auth-redirect',
  '/bind',
  '/register',
  '/oauthLogin/gitee',
  '/pms/kb/document/share'
]

// 路由加载前
router.beforeEach(async (to, from, next) => {
  start()
  loadStart()
  // form-create 渲染器路由：进入前确保 @form-create/element-ui 已注册（懒加载，非首屏）
  if (FORM_CREATE_PATHS.some((p) => to.path.startsWith(p))) {
    await ensureFormCreate()
  }
  // 设计器路由：进入前确保 @form-create/designer 已注册（懒加载，非首屏）
  if (FORM_CREATE_DESIGNER_PATHS.some((p) => to.path.startsWith(p))) {
    await ensureFormCreateDesigner()
  }
  if (getAccessToken()) {
    if (to.path === '/login') {
      next({ path: '/' })
    } else {
      const dictStore = useDictStoreWithOut()
      const userStore = useUserStoreWithOut()
      const permissionStore = usePermissionStoreWithOut()
      // 异步加载字典
      // 另外，间接 issue：https://gitee.com/yudaocode/yudao-ui-admin-vue3/issues/ID9FLI
      if (!dictStore.getIsSetDict) {
        dictStore.setDictMap().then()
      }
      if (!userStore.getIsSetUser) {
        isRelogin.show = true
        await userStore.setUserInfoAction()
        isRelogin.show = false
        // 后端过滤菜单
        await permissionStore.generateRoutes()
        permissionStore.getAddRouters.forEach((route) => {
          router.addRoute(route as unknown as RouteRecordRaw) // 动态添加可访问路由表
        })
        const redirectPath = from.query.redirect
        // 修复跳转时不带参数的问题
        const redirect = typeof redirectPath === 'string' ? redirectPath : to.fullPath
        const redirectLocation = parseRouteLocation(redirect)
        const nextData =
          to.fullPath === redirect
            ? { ...to, replace: true }
            : { ...redirectLocation, replace: true }
        next(nextData)
      } else {
        next()
      }
    }
  } else {
    if (whiteList.some((path) => to.path === path || to.path.startsWith(`${path}/`))) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`) // 否则全部重定向到登录页
    }
  }
})

router.afterEach((to) => {
  useTitle(to?.meta?.title as string)
  done() // 结束Progress
  loadDone()
})
