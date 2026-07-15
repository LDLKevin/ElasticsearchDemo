import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import router from '../router'

const http = axios.create({ baseURL: '/api', timeout: 60000 })

http.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

http.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      const auth = useAuthStore()
      auth.clear()
      if (router.currentRoute.value.name !== 'login') {
        ElMessage.warning('登入已過期，請重新登入')
        router.push({ name: 'login' })
      }
    } else {
      let msg = err.response?.data?.message || err.message || '發生錯誤'
      // blob 回應的錯誤內容需要另外處理，這裡直接顯示概略訊息
      if (err.response?.data instanceof Blob) msg = '操作失敗'
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export default http
