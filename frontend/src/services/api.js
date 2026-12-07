import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
});

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('olp_token') || localStorage.getItem('olp_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.response?.status === 401) {
      const path = window.location.pathname;
      if (path !== '/login' && path !== '/register') {
        sessionStorage.removeItem('olp_token');
        sessionStorage.removeItem('olp_user');
        localStorage.removeItem('olp_token');
        localStorage.removeItem('olp_user');
      }
    }
    return Promise.reject(error);
  }
);

export default api;
