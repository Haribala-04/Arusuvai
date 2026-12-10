import api from './api';

const data = (promise) => promise.then((r) => r.data);

export const authService = {
  login: (payload) => data(api.post('/api/auth/login', payload)),
  register: (payload) => data(api.post('/api/auth/register', payload)),
  profile: () => data(api.get('/api/profile')),
  updateProfile: (payload) => data(api.put('/api/profile', payload)),
  changePassword: (payload) => data(api.put('/api/profile/password', payload)),
};

export const publicService = {
  home: () => data(api.get('/api/home')),
  contact: (payload) => data(api.post('/api/contact', payload)),
};

export const restaurantService = {
  search: (params) => data(api.get('/api/restaurants', { params })),
  filters: () => data(api.get('/api/restaurants/filters')),
  get: (id) => data(api.get(`/api/restaurants/${id}`)),
  menu: (id) => data(api.get(`/api/restaurants/${id}/menu`)),
  availability: (id, date, guests) => data(api.get(`/api/restaurants/${id}/availability`, { params: { date, guests } })),
  create: (payload) => data(api.post('/api/restaurants', payload)),
  update: (id, payload) => data(api.put(`/api/restaurants/${id}`, payload)),
  remove: (id) => api.delete(`/api/restaurants/${id}`),
};

export const reservationService = {
  create: (payload) => data(api.post('/api/reservations', payload)),
  mine: () => data(api.get('/api/reservations/my')),
  get: (id) => data(api.get(`/api/reservations/${id}`)),
  cancel: (id) => data(api.put(`/api/reservations/${id}/cancel`)),
};

export const ownerService = {
  dashboard: () => data(api.get('/api/owner/dashboard')),
  restaurant: () => data(api.get('/api/owner/restaurant')),
  reservations: (params) => data(api.get('/api/owner/reservations', { params })),
  updateStatus: (id, status) => data(api.put(`/api/owner/reservations/${id}/status`, { status })),
  saveHours: (hours) => data(api.put('/api/owner/hours', { hours })),
  upload: (file) => {
    const form = new FormData();
    form.append('file', file);
    return data(api.post('/api/owner/uploads', form));
  },
  addImage: (url, primary) => data(api.post('/api/owner/images', { url, primary })),
  makePrimary: (id) => data(api.put(`/api/owner/images/${id}/primary`)),
  deleteImage: (id) => api.delete(`/api/owner/images/${id}`),
  tables: () => data(api.get('/api/owner/tables')),
  createTable: (payload) => data(api.post('/api/owner/tables', payload)),
  updateTable: (id, payload) => data(api.put(`/api/owner/tables/${id}`, payload)),
  deleteTable: (id) => api.delete(`/api/owner/tables/${id}`),
  menu: () => data(api.get('/api/owner/menu')),
  createCategory: (name) => data(api.post('/api/owner/categories', { name })),
  renameCategory: (id, name) => data(api.put(`/api/owner/categories/${id}`, { name })),
  deleteCategory: (id) => api.delete(`/api/owner/categories/${id}`),
  createItem: (payload) => data(api.post('/api/menu', payload)),
  updateItem: (id, payload) => data(api.put(`/api/menu/${id}`, payload)),
  deleteItem: (id) => api.delete(`/api/menu/${id}`),
};

export const adminService = {
  dashboard: () => data(api.get('/api/admin/dashboard')),
  users: (params) => data(api.get('/api/admin/users', { params })),
  createUser: (payload) => data(api.post('/api/admin/users', payload)),
  setUserActive: (id, active) => data(api.put(`/api/admin/users/${id}/active`, { active })),
  availableOwners: () => data(api.get('/api/admin/owners/available')),
  restaurants: (params) => data(api.get('/api/admin/restaurants', { params })),
  restaurant: (id) => data(api.get(`/api/admin/restaurants/${id}`)),
  createRestaurant: (payload) => data(api.post('/api/restaurants', payload)),
  updateRestaurant: (id, payload) => data(api.put(`/api/restaurants/${id}`, payload)),
  deleteRestaurant: (id) => api.delete(`/api/restaurants/${id}`),
  setRestaurantActive: (id, active) => data(api.put(`/api/admin/restaurants/${id}/active`, { active })),
  reservations: (params) => data(api.get('/api/admin/reservations', { params })),
  messages: (params) => data(api.get('/api/admin/messages', { params })),
};
