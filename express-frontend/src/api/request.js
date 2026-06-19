import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: 'http://localhost:8088/api',
  timeout: 15000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  response => {
    // blob 响应（文件下载）直接返回，不做 JSON 解析
    if (response.config.responseType === 'blob') {
      // 检查是否是错误信息以 JSON 形式返回的 blob
      const data = response.data
      if (data.type && data.type.includes('application/json')) {
        // 后端可能返回了 JSON 错误信息的 blob
        const reader = new FileReader()
        return new Promise((resolve, reject) => {
          reader.onload = () => {
            try {
              const json = JSON.parse(reader.result)
              ElMessage.error(json.message || '导出失败')
              reject(new Error(json.message))
            } catch {
              reject(new Error('导出失败'))
            }
          }
          reader.readAsText(data)
        })
      }
      return data // 返回原始 Blob 数据
    }

    const data = response.data
    if (data.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
      return Promise.reject(new Error(data.message))
    }
    if (data.code !== 200) {
      // 支持 config.silent 静默模式（不弹错误提示，由调用方自行处理）
      if (!response.config.silent) {
        ElMessage.error(data.message || '请求失败')
      }
      return Promise.reject(new Error(data.message))
    }
    return data
  },
  error => {
    if (error.response && error.response.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
    }
    if (!error.config?.silent) {
      ElMessage.error('网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
