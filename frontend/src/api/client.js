import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
});

let refreshPromise = null;

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('fb_access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (
      error.response?.status === 401 &&
      !originalRequest?._retry &&
      !originalRequest?.url?.includes('/auth/login') &&
      !originalRequest?.url?.includes('/auth/refresh')
    ) {
      const refreshToken = localStorage.getItem('fb_refresh_token');
      if (refreshToken) {
        originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = axios
              .post(`${API_BASE_URL}/auth/refresh`, { refreshToken })
              .finally(() => {
                refreshPromise = null;
              });
          }
          const res = await refreshPromise;
          localStorage.setItem('fb_access_token', res.data.accessToken);
          localStorage.setItem('fb_refresh_token', res.data.refreshToken);
          originalRequest.headers.Authorization = `Bearer ${res.data.accessToken}`;
          return api(originalRequest);
        } catch {
          localStorage.removeItem('fb_access_token');
          localStorage.removeItem('fb_refresh_token');
        }
      }
    }
    return Promise.reject(error);
  }
);

export function extractErrorMessage(err) {
  const data = err?.response?.data;
  if (!data) {
    return err?.message || 'Network or server error';
  }
  if (Array.isArray(data.errors) && data.errors.length > 0) {
    return data.errors.map((e) => `${e.field}: ${e.message}`).join(' | ');
  }
<<<<<<< HEAD
  const message = [data.detail, data.message, data.title, data.error]
    .find((value) => typeof value === 'string' && value.trim());
  return message || 'Request failed';
=======
  return data.detail || data.title || 'Request failed';
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
}

export default api;
