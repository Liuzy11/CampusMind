import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截：附加认证头
service.interceptors.request.use((config) => {
  const token = localStorage.getItem('cm_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截：解包 {code,msg,data}；code!=0 视为错误
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code !== 0) {
        if (res.code === 401) {
          handleUnauthorized()
        } else {
          ElMessage.error(res.msg || '请求失败')
        }
        return Promise.reject(new Error(res.msg || '请求失败'))
      }
      return res.data
    }
    return res
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      handleUnauthorized()
    } else {
      const msg =
        error.response?.data?.msg || error.message || '网络异常，请稍后重试'
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

function handleUnauthorized() {
  localStorage.removeItem('cm_token')
  localStorage.removeItem('cm_user')
  ElMessage.warning('登录已过期，请重新登录')
  // 动态引入避免循环依赖
  import('../router').then((m) => {
    const router = m.default
    if (router.currentRoute.value.path !== '/login') {
      router.replace({ path: '/login' })
    }
  })
}

export default service
