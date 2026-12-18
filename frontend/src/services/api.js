import axios from 'axios';
import { isPublicAuthRequest, shouldRedirectToLogin } from '../utils/authRoutes.js';

const api = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json'
  }
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('foodbridge_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
}, (error) => Promise.reject(error));

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.data?.detail && !error.response.data.message) {
      error.response.data.message = error.response.data.detail;
    }
    if (error.response?.status === 401 && !isPublicAuthRequest(error)) {
      localStorage.removeItem('foodbridge_token');
      if (shouldRedirectToLogin(error, window.location.pathname)) window.location.assign('/login');
    }
    return Promise.reject(error);
  }
);

export default api;
