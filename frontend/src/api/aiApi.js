import axiosClient from './axiosClient';

export const aiApi = {
  assistBorrow: (payload) => axiosClient.post('/ai/tu-van-muon', payload),
  analyzeKpi: (params = {}) => axiosClient.get('/ai/phan-tich-kpi', { params }),
};
