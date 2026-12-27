import axiosClient from './axiosClient';

export const khoApi = {
  listInventories: () => axiosClient.get('/kho/kiem-ke'),
  getInventory: (id) => axiosClient.get(`/kho/kiem-ke/${id}`),
  openInventory: (data) => axiosClient.post('/kho/kiem-ke', data),
  scanInventory: (id, data) => axiosClient.post(`/kho/kiem-ke/${id}/quet`, data),
  closeInventory: (id) => axiosClient.post(`/kho/kiem-ke/${id}/chot`),
  listMaintenances: (params) => axiosClient.get('/kho/bao-tri', { params }),
  createMaintenance: (data) => axiosClient.post('/kho/bao-tri', data),
  completeMaintenance: (id, data) => axiosClient.put(`/kho/bao-tri/${id}/nghiem-thu`, data),
};
