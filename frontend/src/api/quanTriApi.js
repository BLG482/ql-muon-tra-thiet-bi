import axiosClient from './axiosClient';

export const quanTriApi = {
  getDashboardKpi: (params) => axiosClient.get('/admin/dashboard/kpi', { params }),
  exportReport: (params) =>
    axiosClient.get('/admin/bao-cao/export', { params, responseType: 'blob' }),

  // U17 — Danh mục thiết bị
  listCategories: () => axiosClient.get('/admin/danh-muc'),
  createCategory: (data) => axiosClient.post('/admin/danh-muc', data),
  updateCategory: (id, data) => axiosClient.put(`/admin/danh-muc/${id}`, data),
  deleteCategory: (id) => axiosClient.delete(`/admin/danh-muc/${id}`),

  // U17 — Mẫu thiết bị & Upload ảnh
  listModels: () => axiosClient.get('/admin/mau-thiet-bi'),
  createModel: (data) => axiosClient.post('/admin/mau-thiet-bi', data),
  updateModel: (id, data) => axiosClient.put(`/admin/mau-thiet-bi/${id}`, data),
  deleteModel: (id) => axiosClient.delete(`/admin/mau-thiet-bi/${id}`),
  uploadModelImage: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return axiosClient.post('/admin/mau-thiet-bi/upload-image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },

  // U17 — Phòng kho & Nhân viên phụ trách
  listRooms: () => axiosClient.get('/admin/phong-kho'),
  listStaffOptions: () => axiosClient.get('/admin/nhan-vien-phu-trach'),
  createRoom: (data) => axiosClient.post('/admin/phong-kho', data),
  updateRoom: (id, data) => axiosClient.put(`/admin/phong-kho/${id}`, data),
  deleteRoom: (id) => axiosClient.delete(`/admin/phong-kho/${id}`),

  // U18 — Chính sách mượn & Tham số hệ thống
  getPolicies: () => axiosClient.get('/admin/chinh-sach'),
  updatePolicy: (id, data) => axiosClient.put(`/admin/chinh-sach/${id}`, data),
  getConfigs: () => axiosClient.get('/admin/cau-hinh'),
  updateConfig: (id, data) => axiosClient.put(`/admin/cau-hinh/${id}`, data),

  // U19 — Tài khoản, RBAC & Import Excel (T08)
  getUsers: (params) => axiosClient.get('/admin/tai-khoan', { params }),
  createUser: (data) => axiosClient.post('/admin/tai-khoan', data),
  updateUser: (id, data) => axiosClient.put(`/admin/tai-khoan/${id}`, data),
  toggleUserStatus: (id, trangThai) =>
    axiosClient.post(`/admin/tai-khoan/${id}/trang-thai`, { trangThai }),
  resetUserPassword: (id, data) =>
    axiosClient.post(`/admin/tai-khoan/${id}/reset-password`, data),
  deleteUser: (id) => axiosClient.delete(`/admin/tai-khoan/${id}`),
  restoreUser: (id) => axiosClient.post(`/admin/tai-khoan/${id}/khoi-phuc`),
  downloadUserTemplate: () =>
    axiosClient.get('/admin/tai-khoan/import-template', { responseType: 'blob' }),
  importUsersExcel: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return axiosClient.post('/admin/tai-khoan/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};
