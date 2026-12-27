import axiosClient from './axiosClient';

export const viPhamApi = {
  listViolations: (params) => axiosClient.get('/vi-pham', { params }),
  getViolationPreview: (phieuId) => axiosClient.get(`/vi-pham/goi-y/${phieuId}`),
  createViolation: (data) => axiosClient.post('/vi-pham', data),
  payViolation: (id) => axiosClient.post(`/vi-pham/${id}/thanh-toan`),
  sendOverdueReminder: (phieuId, data) => axiosClient.post(`/vi-pham/don-doc/${phieuId}`, data),
};
