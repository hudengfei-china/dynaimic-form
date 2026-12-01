import axios, { AxiosError, AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from 'axios'

import { ElMessage, ElMessageBox, ElNotification } from 'element-plus'
import qs from 'qs'
import { config } from '@/config/axios/config'
import {
  getAccessToken,
  getRefreshToken,
  getTenantId,
  getVisitTenantId,
  removeToken,
  setToken
} from '@/utils/auth'
import errorCode from './errorCode'

import { resetRouter } from '@/router'
import { deleteUserCache } from '@/hooks/web/useCache'
import { ApiEncrypt } from '@/utils/encrypt'

const tenantEnable = import.meta.env.VITE_APP_TENANT_ENABLE
const { result_code, base_url, request_timeout } = config

// 需要忽略的提示。忽略后，自动 Promise.reject('error')
const ignoreMsgs = [
  '无效的刷新令牌', // 刷新令牌被删除时，不用提示
  '刷新令牌已过期' // 使用刷新令牌，刷新获取新的访问令牌时，结果因为过期失败，此时需要忽略。否则，会导致继续 401，无法跳转到登出界面
]
// 是否显示重新登录
export const isRelogin = { show: false }
// Axios 无感知刷新令牌，参考 https://www.dashingdog.cn/article/11 与 https://segmentfault.com/a/1190000020210980 实现
// 请求队列：刷新期间所有 401 请求在此排队，刷新成功后用新 token 重放，失败则统一 reject
type PendingRequest = {
  config: InternalAxiosRequestConfig
  resolve: (value: any) => void
  reject: (reason?: any) => void
}
let requestList: PendingRequest[] = []
// 是否正在刷新中
let isRefreshToken = false
// 请求白名单，无须 token 的接口
const whiteList: string[] = ['/login', '/refresh-token']

// 创建axios实例
const service: AxiosInstance = axios.create({
  baseURL: base_url, // api 的 base_url
  timeout: request_timeout, // 请求超时时间
  withCredentials: false, // 禁用 Cookie 等信息
  // 自定义参数序列化函数
  paramsSerializer: (params) => {
    return qs.stringify(params, { allowDots: true })
  }
})

// request拦截器
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    // 是否需要设置访问租户；该配置仅供前端请求拦截器使用，不作为请求头发送
    const isVisitTenant = config.headers.get('isVisitTenant') !== false
    config.headers.delete('isVisitTenant')
    // 是否需要设置 token；命中白名单的接口（如 /login）不带 token
    // 只要没有明确写 isToken: false，就默认需要 Token
    let isToken = (config!.headers || {}).isToken !== false
    if (isToken && whiteList.some((v) => config.url?.includes(v))) {
      isToken = false
    }
    if (getAccessToken() && isToken) {
      config.headers.Authorization = 'Bearer ' + getAccessToken() // 让每个请求携带自定义 token
    }
    // 设置租户
    if (tenantEnable && tenantEnable === 'true') {
      const tenantId = getTenantId()
      if (tenantId) config.headers['tenant-id'] = tenantId
      // 只有登录时，才设置 visit-tenant-id 访问租户
      const visitTenantId = getVisitTenantId()
      if (config.headers.Authorization && visitTenantId && isVisitTenant) {
        config.headers['visit-tenant-id'] = visitTenantId
      }
    }
    const method = config.method?.toUpperCase()
    // 防止 GET 请求缓存
    if (method === 'GET') {
      config.headers['Cache-Control'] = 'no-cache'
      config.headers['Pragma'] = 'no-cache'
    }
    // 自定义参数序列化函数
    else if (method === 'POST') {
      const contentType = config.headers['Content-Type'] || config.headers['content-type']
      if (contentType === 'application/x-www-form-urlencoded') {
        if (config.data && typeof config.data !== 'string') {
          config.data = qs.stringify(config.data)
        }
      }
    }
    // 是否 API 加密
    if ((config!.headers || {}).isEncrypt && !(config!.headers || {}).isEncrypted) {
      try {
        // 加密请求数据
        if (config.data) {
          config.data = ApiEncrypt.encryptRequest(config.data)
          // 设置加密标识头
          config.headers[ApiEncrypt.getEncryptHeader()] = 'true'
        }
      } catch (error) {
        console.error('请求数据加密失败:', error)
        throw error
      }
    }
    return config
  },
  (error: AxiosError) => {
    // Do something with request error
    console.log(error) // for debug
    return Promise.reject(error)
  }
)

// response 拦截器
service.interceptors.response.use(
  async (response: AxiosResponse<any>) => {
    let { data } = response
    const config = response.config
    if (!data) {
      // 返回“[HTTP]请求没有返回值”;
      throw new Error()
    }

    // 检查是否需要解密响应数据
    const encryptHeader = ApiEncrypt.getEncryptHeader()
    const isEncryptResponse =
      response.headers[encryptHeader] === 'true' ||
      response.headers[encryptHeader.toLowerCase()] === 'true'
    if (isEncryptResponse && typeof data === 'string') {
      try {
        // 解密响应数据
        data = ApiEncrypt.decryptResponse(data)
      } catch (error) {
        console.error('响应数据解密失败:', error)
        throw new Error('响应数据解密失败: ' + (error as Error).message)
      }
    }

    const { t } = useI18n()
    // 未设置状态码则默认成功状态
    // 二进制数据则直接返回，例如说 Excel 导出
    if (
      response.request.responseType === 'blob' ||
      response.request.responseType === 'arraybuffer'
    ) {
      // 注意：如果导出的响应为 json，说明可能失败了，不直接返回进行下载
      if (response.data.type !== 'application/json') {
        return response.data
      }
      data = await new Response(response.data).json()
    }
    const code = data.code ?? result_code
    // 获取错误信息
    const msg = data.msg || errorCode[code] || errorCode['default']
    if (ignoreMsgs.indexOf(msg) !== -1) {
      // 如果是忽略的错误码，直接返回 msg 异常
      return Promise.reject(msg)
    } else if (code === 401) {
      // 刷新令牌请求自身返回 401（刷新令牌已失效）：不能再走刷新流程，
      // 否则 isRefreshToken 一直是 true，本次刷新永远等不到结果、队列也不会被释放 —— 直接登出。
      if ((config as any)._isRefreshRequest) {
        return handleAuthorized()
      }
      return handle401(config)
    } else if (code === 500) {
      // 后端业务异常会带具体 msg，优先展示业务文案；无 msg 时才兜底通用 500 提示
      ElMessage.error(data.msg || t('sys.api.errMsg500'))
      return Promise.reject(new Error(msg))
    } else if (code === 901) {
      ElMessage.error({
        offset: 300,
        dangerouslyUseHTMLString: true,
        message:
          '<div>' +
          t('sys.api.errMsg901') +
          '</div>' +
          '<div> &nbsp; </div>' +
          '<div>参考 https://doc.iocoder.cn/ 教程</div>' +
          '<div> &nbsp; </div>' +
          '<div>5 分钟搭建本地环境</div>'
      })
      return Promise.reject(new Error(msg))
    } else if (code !== 0 && code !== 200) {
      if (msg === '无效的刷新令牌') {
        // hard coding：忽略这个提示，直接登出
        console.log(msg)
        return handleAuthorized()
      } else {
        ElNotification.error({ title: msg })
      }
      return Promise.reject('error')
    } else {
      return data
    }
  },
  (error: AxiosError) => {
    console.log('err' + error) // for debug
    let { message } = error
    const { t } = useI18n()
    if (message === 'Network Error') {
      message = t('sys.api.errorMessage')
    } else if (message.includes('timeout')) {
      message = t('sys.api.apiTimeoutMessage')
    } else if (message.includes('Request failed with status code')) {
      message = t('sys.api.apiRequestFailed') + message.substr(message.length - 3)
    }
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

/**
 * 处理 401：无感知刷新 Token
 * 返回一个 Promise，成功后 resolve 重放结果，失败则 reject
 *
 * 三道防线（都是踩过的坑）：
 * 1. 刷新请求自身 401：拦截器里直接登出，不进本方法（见响应拦截器）；
 * 2. 同一请求重放后仍 401：标记 `_retriedAfterRefresh`，直接登出，绝不二次刷新；
 * 3. 刷新失败：队列里的请求必须**主动 reject**，否则它们的调用方永远 pending（页面一直转圈）。
 */
const handle401 = async (config: InternalAxiosRequestConfig): Promise<any> => {
  const cfg = config as InternalAxiosRequestConfig & {
    _isRefreshRequest?: boolean
    _retriedAfterRefresh?: boolean
  }

  // 1. 已经用新 token 重放过一次还是 401 → 新 token 不被接受，别再刷了
  if (cfg._retriedAfterRefresh) {
    return handleAuthorized()
  }
  cfg._retriedAfterRefresh = true

  // 2. 没有刷新令牌（例如登录页残留请求）→ 走登出
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    return handleAuthorized()
  }

  // 3. 已有请求在刷新 → 排队等待，由刷新方统一回放
  if (isRefreshToken) {
    return new Promise((resolve, reject) => {
      requestList.push({ config: cfg, resolve, reject })
    })
  }

  // 4. 我来刷新
  isRefreshToken = true
  try {
    // 注意：service 的响应拦截器已经返回 CommonResult 本体（{ code, data, msg }），
    // 业务数据在 res.data（不是 res.data.data）。多解一层会拿到 undefined，
    // 导致误判为「刷新失败」→ 每 30 分钟 access token 过期后弹「登录超时」。
    // 兼容 jeecg 风格 Result（result 字段），与 axios/index.ts 的 unwrap 保持一致。
    const res = await refreshTokenApi(refreshToken)
    const newToken = res?.data ?? res?.result
    if (!newToken?.accessToken) {
      throw new Error('刷新令牌返回数据为空')
    }
    setToken(newToken)

    // 5. 刷新成功：回放排队请求 + 当前请求
    const token = newToken.accessToken as string
    const waiting = requestList
    requestList = []
    waiting.forEach((item) => {
      replayRequest(item.config, token).then(item.resolve).catch(item.reject)
    })
    return replayRequest(cfg, token)
  } catch (err) {
    // 6. 刷新失败：把排队的请求全部 reject 掉（不能只是丢弃，否则调用方永远挂起）
    const waiting = requestList
    requestList = []
    waiting.forEach((item) => item.reject(err))
    // handleAuthorized 内部会 reject，这里吃掉，保证按原始错误抛给调用方
    try {
      await handleAuthorized()
    } catch {
      // 弹窗已展示，忽略其 reject
    }
    return Promise.reject(err)
  } finally {
    isRefreshToken = false
  }
}

/** 重放请求：更新 token + 处理加密标记 */
const replayRequest = (
  config: InternalAxiosRequestConfig,
  token: string
): Promise<any> => {
  config.headers.Authorization = `Bearer ${token}`
  // 已加密的请求，重放时标记为已加密，避免二次加密
  if (config.headers.isEncrypt) {
    config.headers.isEncrypted = true
  }
  return service(config)
}

/** 刷新令牌接口（独立，走统一 axios 实例） */
const refreshTokenApi = async (refreshToken: string): Promise<any> => {
  return await service.post('/system/auth/refresh-token', null, {
    params: { refreshToken },
    headers: {
      'tenant-id': getTenantId(),
      isToken: false // 白名单，不带旧 token
    },
    // 标记：这次请求本身就是刷新令牌，响应 401 时不能再触发刷新（会死锁）
    _isRefreshRequest: true
  } as any)
}
// const refreshToken = async () => {
//   axios.defaults.headers.common['tenant-id'] = getTenantId()
//   return await axios.post(base_url + '/system/auth/refresh-token?refreshToken=' + getRefreshToken())
// }
const handleAuthorized = () => {
  const { t } = useI18n()
  if (!isRelogin.show) {
    // 如果已经到登录页面则不进行弹窗提示
    if (window.location.href.includes('login')) {
      return
    }
    isRelogin.show = true
    ElMessageBox.confirm(t('sys.api.timeoutMessage'), t('common.confirmTitle'), {
      showCancelButton: false,
      closeOnClickModal: false,
      showClose: false,
      closeOnPressEscape: false,
      confirmButtonText: t('login.relogin'),
      type: 'warning'
    }).then(() => {
      resetRouter() // 重置静态路由表
      deleteUserCache() // 删除用户缓存
      removeToken()
      isRelogin.show = false
      // 干掉token后再走一次路由让它过router.beforeEach的校验
      window.location.href = window.location.href
    })
  }
  return Promise.reject(t('sys.api.timeoutMessage'))
}
export { service }
