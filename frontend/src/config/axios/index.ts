import { service } from './service'

import { config } from './config'

const { default_headers } = config

const request = (option: any) => {
  const { headersType, headers, ...otherOption } = option
  return service({
    ...otherOption,
    headers: {
      'Content-Type': headersType || default_headers,
      ...headers
    }
  })
}
/**
 * 兼容两套「后端统一响应包装」，避免不同模块拿到不同层级的数据。
 *
 * 1. jeecg 风格 `Result<T>`：`{ success, code, message, result, timestamp }`
 *    返回完整响应体，调用方取 `res.result`。
 * 2. yudao 风格 `CommonResult<T>`：`{ code, msg, data }`
 *    返回业务数据 `res.data`。
 *
 * 判定依据：顶层同时存在 `success` 与 `timestamp` 才视为 jeecg `Result`。
 */
const unwrap = (res: any) => {
  if (res && typeof res === 'object' && 'success' in res && 'timestamp' in res) {
    return res
  }
  return res?.data
}

export default {
  get: async <T = any>(option: any) => {
    const res = await request({ method: 'GET', ...option })
    return unwrap(res) as unknown as T
  },
  post: async <T = any>(option: any) => {
    const res = await request({ method: 'POST', ...option })
    return unwrap(res) as unknown as T
  },
  postOriginal: async (option: any) => {
    const res = await request({ method: 'POST', ...option })
    return res
  },
  delete: async <T = any>(option: any) => {
    const res = await request({ method: 'DELETE', ...option })
    return unwrap(res) as unknown as T
  },
  put: async <T = any>(option: any) => {
    const res = await request({ method: 'PUT', ...option })
    return unwrap(res) as unknown as T
  },
  download: async <T = any>(option: any) => {
    const res = await request({ method: 'GET', responseType: 'blob', ...option })
    return res as unknown as Promise<T>
  },
  upload: async <T = any>(option: any) => {
    option.headersType = 'multipart/form-data'
    const res = await request({ method: 'POST', ...option })
    return res as unknown as Promise<T>
  }
}
