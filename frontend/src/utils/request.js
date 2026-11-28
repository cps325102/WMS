import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '',   // 改为空字符串，让请求走相对路径
  timeout: 10000
})

// 登录态失效统一处理：清空本地存储并跳回登录页
const expireToLogin = (msg) => {
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  ElMessage.error(msg || '登录已过期，请重新登录')
  if (!window.location.pathname.startsWith('/login')) {
    window.location.href = '/login'
  }
}

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  response => {
    const data = response.data
    if (data.code === 401) {
      expireToLogin(data.message)
      return Promise.reject(data)
    }
    if (data.code && data.code !== 200) {
      ElMessage.error(data.message || '请求失败')
      return Promise.reject(data)
    }
    return data
  },
  error => {
    if (error.response?.status === 401) {
      expireToLogin(error.response.data?.message)
    } else {
      ElMessage.error(error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request
