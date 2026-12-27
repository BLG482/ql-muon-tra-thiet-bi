import axiosClient from './axiosClient';

export const thietBiApi = {
  getFilters: () => axiosClient.get('/thiet-bi/filters'),
  searchAvailable: (params) => axiosClient.get('/thiet-bi/available', { params }),
  getAvailableUnits: (mauTbId) => axiosClient.get('/thiet-bi/available-units', { params: { mauTbId } }),
  listUnits: (params) => axiosClient.get('/thiet-bi/units', { params }),
  getDetail: (id) => axiosClient.get(`/thiet-bi/${id}`),
  createUnit: (data) => axiosClient.post('/thiet-bi', data),
  updateUnit: (id, data) => axiosClient.put(`/thiet-bi/${id}`, data),
  softDeleteUnit: (id) => axiosClient.delete(`/thiet-bi/${id}`),
  getQrSticker: (id) => axiosClient.get(`/thiet-bi/${id}/qr`),
};
