import http from './http'

export const login = (userId, password) =>
  http.post('/auth/login', { userId, password }).then((r) => r.data)

export const listDocuments = (params) =>
  http.get('/documents', { params }).then((r) => r.data)

export const getDocument = (id) => http.get(`/documents/${id}`).then((r) => r.data)

export const getDocStats = () => http.get('/documents/stats').then((r) => r.data)

export const getDocText = (id, version) =>
  http
    .get(`/documents/${id}/text`, { params: version ? { version } : {} })
    .then((r) => r.data.text)

export const uploadDocument = (file, categoryId, tags) => {
  const form = new FormData()
  form.append('file', file)
  const params = {}
  if (categoryId) params.categoryId = categoryId
  if (tags?.length) params.tags = tags
  return http.post('/documents', form, { params }).then((r) => r.data)
}

export const uploadVersion = (id, file) => {
  const form = new FormData()
  form.append('file', file)
  return http.post(`/documents/${id}/versions`, form).then((r) => r.data)
}

export const deleteDocument = (id) => http.delete(`/documents/${id}`).then((r) => r.data)

export const fetchFileBlob = (id, { version, preview } = {}) =>
  http
    .get(`/documents/${id}/${preview ? 'preview' : 'download'}`, {
      params: version ? { version } : {},
      responseType: 'blob'
    })
    .then((r) => r)

export const search = (params) => http.get('/search', { params }).then((r) => r.data)

export const listCategories = () => http.get('/categories').then((r) => r.data)
export const createCategory = (name, parentId) =>
  http.post('/categories', { name, parentId }).then((r) => r.data)
export const renameCategory = (id, name) =>
  http.put(`/categories/${id}`, { name }).then((r) => r.data)
export const deleteCategory = (id) => http.delete(`/categories/${id}`).then((r) => r.data)

export const listTags = () => http.get('/tags').then((r) => r.data)

/** 觸發瀏覽器下載 */
export async function downloadFile(id, version, fallbackName) {
  const res = await fetchFileBlob(id, { version })
  const url = URL.createObjectURL(res.data)
  const a = document.createElement('a')
  a.href = url
  a.download = filenameFromDisposition(res.headers['content-disposition']) || fallbackName || 'file'
  a.click()
  URL.revokeObjectURL(url)
}

function filenameFromDisposition(disposition) {
  if (!disposition) return null
  const star = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  if (star) return decodeURIComponent(star[1])
  const plain = /filename="?([^";]+)"?/i.exec(disposition)
  return plain ? plain[1] : null
}

export function formatSize(bytes) {
  if (bytes == null) return ''
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function formatTime(iso) {
  if (!iso) return ''
  return new Date(iso).toLocaleString('zh-TW', { hour12: false })
}
