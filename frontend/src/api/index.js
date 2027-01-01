import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  registerCreator: (data) => request.post('/auth/register/creator', data)
}

export const userApi = {
  me: () => request.get('/users/me'),
  update: (data) => request.put('/users/me', data),
  password: (data) => request.put('/users/me/password', data),
  myNotes: (params) => request.get('/users/me/notes', { params }),
  favoriteShops: (params) => request.get('/users/me/favorites/shops', { params }),
  favoriteNotes: (params) => request.get('/users/me/favorites/notes', { params }),
  myComments: (params) => request.get('/users/me/comments', { params }),
  likedNotes: (params) => request.get('/users/me/likes/notes', { params }),
  creators: (limit = 6) => request.get('/users/creators', { params: { limit } }),
  detail: (id) => request.get(`/users/${id}`),
  roleNotice: () => request.get('/users/me/role-notice'),
  ackRoleNotice: () => request.post('/users/me/role-notice/ack')
}

export const categoryApi = {
  list: () => request.get('/categories')
}

export const filterApi = {
  list: (type) => request.get('/filters', { params: { type } })
}

export const shopApi = {
  page: (params) => request.get('/shops', { params }),
  hot: (limit = 6) => request.get('/shops/hot', { params: { limit } }),
  regions: () => request.get('/shops/regions'),
  detail: (id) => request.get(`/shops/${id}`),
  favorite: (id, favorite = true) => request.post(`/shops/${id}/favorite`, null, { params: { favorite } })
}

export const noteApi = {
  page: (params) => request.get('/notes', { params }),
  recommend: (limit = 6) => request.get('/notes/recommend', { params: { limit } }),
  detail: (id) => request.get(`/notes/${id}`),
  create: (data) => request.post('/notes', data),
  update: (id, data) => request.put(`/notes/${id}`, data),
  remove: (id) => request.delete(`/notes/${id}`),
  like: (id, like = true) => request.post(`/notes/${id}/like`, null, { params: { like } }),
  favorite: (id, favorite = true) => request.post(`/notes/${id}/favorite`, null, { params: { favorite } })
}

export const commentApi = {
  page: (params) => request.get('/comments', { params }),
  mine: (params) => request.get('/comments/mine', { params }),
  add: (data) => request.post('/comments', data),
  remove: (id) => request.delete(`/comments/${id}`)
}

export const shareApi = {
  create: (data) => request.post('/shares', data)
}

export const searchApi = {
  search: (params) => request.get('/search', { params }),
  hotKeywords: (limit = 10) => request.get('/search/hot-keywords', { params: { limit } }),
  suggest: (keyword) => request.get('/search/suggest', { params: { keyword } })
}

export const statsApi = {
  home: () => request.get('/stats/home')
}

export const creatorApi = {
  apply: (data) => request.post('/creator/apply', data),
  latest: () => request.get('/creator/apply/latest')
}

export const fileApi = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/files/upload', form)
  }
}

export const adminApi = {
  stats: (days = 7) => request.get('/admin/stats', { params: { days } }),
  users: (params) => request.get('/admin/users', { params }),
  changeUserStatus: (id, status) => request.put(`/admin/users/${id}/status`, { status }),
  changeUserRole: (id, role, reason) => request.put(`/admin/users/${id}/role`, { role, reason }),
  resetPassword: (id, password) => request.put(`/admin/users/${id}/password`, { password }),
  shops: (params) => request.get('/admin/shops', { params }),
  createShop: (data) => request.post('/admin/shops', data),
  updateShop: (id, data) => request.put(`/admin/shops/${id}`, data),
  deleteShop: (id) => request.delete(`/admin/shops/${id}`),
  changeShopStatus: (id, status) => request.put(`/admin/shops/${id}/status`, { status }),
  saveDish: (shopId, data) => request.post(`/admin/shops/${shopId}/dishes`, data),
  deleteDish: (id) => request.delete(`/admin/dishes/${id}`),
  updateDishStatus: (id, status) => request.put(`/admin/dishes/${id}/status`, null, { params: { status } }),
  notes: (params) => request.get('/admin/notes', { params }),
  shopNoteStats: () => request.get('/admin/shop-note-stats'),
  auditNote: (id, data) => request.put(`/admin/notes/${id}/audit`, data),
  offlineNote: (id) => request.put(`/admin/notes/${id}/offline`),
  onlineNote: (id) => request.put(`/admin/notes/${id}/online`),
  comments: (params) => request.get('/admin/comments', { params }),
  auditWords: (params) => request.get('/admin/audit-words', { params }),
  addAuditWord: (data) => request.post('/admin/audit-words', data),
  deleteAuditWord: (id) => request.delete(`/admin/audit-words/${id}`),
  changeCommentStatus: (id, status, remark) => request.put(`/admin/comments/${id}/status`, { status, remark }),
  creatorApplies: (params) => request.get('/admin/creator-applies', { params }),
  auditCreator: (id, data) => request.put(`/admin/creator-applies/${id}/audit`, data),
  categories: () => request.get('/admin/categories'),
  createCategory: (data) => request.post('/admin/categories', data),
  updateCategory: (id, data) => request.put(`/admin/categories/${id}`, data),
  deleteCategory: (id) => request.delete(`/admin/categories/${id}`),
  filters: (type) => request.get('/admin/filters', { params: { type } }),
  createFilter: (data) => request.post('/admin/filters', data),
  updateFilter: (id, data) => request.put(`/admin/filters/${id}`, data),
  deleteFilter: (id) => request.delete(`/admin/filters/${id}`)
}
