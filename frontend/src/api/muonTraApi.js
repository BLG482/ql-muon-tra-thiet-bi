import axiosClient from './axiosClient';

export const muonTraApi = {
  listLoans: (params) => axiosClient.get('/phieu-muon', { params }),
  createLoan: (data) => axiosClient.post('/phieu-muon', data),
  getMyLoans: () => axiosClient.get('/phieu-muon/me'),
  getMyOverview: () => axiosClient.get('/phieu-muon/me/tong-quan'),
  getLoanHistoryLogs: (id) => axiosClient.get(`/phieu-muon/${id}/lich-su`),
  cancelLoan: (id, data) => axiosClient.post(`/phieu-muon/${id}/huy`, data),
  requestExtension: (id, data) => axiosClient.post(`/phieu-muon/${id}/gia-han`, data),
  listExtensions: (params) => axiosClient.get('/phieu-muon/gia-han', { params }),
  reviewExtension: (ycId, data) => axiosClient.post(`/phieu-muon/gia-han/${ycId}/duyet`, data),
  approveLoan: (id) => axiosClient.post(`/phieu-muon/${id}/duyet`),
  rejectLoan: (id, data) => axiosClient.post(`/phieu-muon/${id}/tu-choi`, data),
  handoverLoan: (id, data) => axiosClient.post(`/phieu-muon/${id}/ban-giao`, data),
  returnLoan: (id, data) => axiosClient.post(`/phieu-muon/${id}/nhan-tra`, data),
  getMyNotifications: () => axiosClient.get('/thong-bao/me'),
  markNotificationRead: (id) => axiosClient.put(`/thong-bao/${id}/doc`),
  markAllNotificationsRead: () => axiosClient.put('/thong-bao/doc-tat-ca'),
};
