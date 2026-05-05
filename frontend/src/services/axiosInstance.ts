import axios, { AxiosError, AxiosInstance, InternalAxiosRequestConfig } from 'axios';
import type { ErrorResponse } from '../types';
import { showError } from '../utils/errorHandler';

const TOKEN_KEY = 'vms_token';
const REFRESH_KEY = 'vms_refresh_token';

export const tokenStorage = {
  getToken: () => localStorage.getItem(TOKEN_KEY),
  getRefreshToken: () => localStorage.getItem(REFRESH_KEY),
  setTokens: (token: string, refreshToken: string) => {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(REFRESH_KEY, refreshToken);
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
  },
};

const api: AxiosInstance = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = tokenStorage.getToken();
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let isRefreshing = false;
let queue: { resolve: (v?: unknown) => void; reject: (r?: unknown) => void; config: InternalAxiosRequestConfig }[] = [];

function processQueue(error: unknown, token: string | null) {
  queue.forEach((p) => {
    if (error) p.reject(error);
    else if (token && p.config.headers) {
      p.config.headers.Authorization = `Bearer ${token}`;
      p.resolve(api(p.config));
    }
  });
  queue = [];
}

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ErrorResponse>) => {
    const original = error.config as InternalAxiosRequestConfig & { _retry?: boolean };
    if (!original) return Promise.reject(error);

    const status = error.response?.status;
    const url = original.url || '';

    if (status === 401 && !url.includes('/auth/') && !original._retry) {
      const refreshToken = tokenStorage.getRefreshToken();
      if (!refreshToken) {
        tokenStorage.clear();
        if (window.location.pathname !== '/login') window.location.href = '/login';
        return Promise.reject(error);
      }
      if (isRefreshing) {
        return new Promise((resolve, reject) => queue.push({ resolve, reject, config: original }));
      }
      original._retry = true;
      isRefreshing = true;
      try {
        const resp = await axios.post('/api/auth/refresh-token', { refreshToken });
        const data = resp.data?.data;
        if (data?.token) {
          tokenStorage.setTokens(data.token, data.refreshToken);
          processQueue(null, data.token);
          if (original.headers) original.headers.Authorization = `Bearer ${data.token}`;
          return api(original);
        }
        throw new Error('No token in refresh response');
      } catch (refreshErr) {
        processQueue(refreshErr, null);
        tokenStorage.clear();
        if (window.location.pathname !== '/login') window.location.href = '/login';
        return Promise.reject(refreshErr);
      } finally {
        isRefreshing = false;
      }
    }

    // Toast a clean, user-facing message for every non-auth endpoint failure
    if (status && status >= 400 && !url.includes('/auth/login')) {
      showError(error);
    }
    return Promise.reject(error);
  }
);

export default api;
