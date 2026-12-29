import axiosClient from './axiosClient';

export const authApi = {
  login: (data) => axiosClient.post('/auth/login', data),
  logout: () => axiosClient.post('/auth/logout'),
  getProfile: () => axiosClient.get('/auth/me'),
  updateProfile: (data) => axiosClient.put('/auth/me', data),
  changePassword: (data) => axiosClient.put('/auth/password', data),
  getPublicConfig: () => axiosClient.get('/cau-hinh/cong-khai'),
};
