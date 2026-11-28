import axios from 'axios';
import type { ApiErrorResponse } from '../types/common.types';

export interface RequestOptions {
  signal?: AbortSignal;
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  timeout: 15000,
});

api.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (import.meta.env.DEV && !axios.isCancel(error)) {
      if (axios.isAxiosError<ApiErrorResponse>(error)) {
        console.error('JobMatch API request failed', {
          url: error.config?.url,
          method: error.config?.method,
          status: error.response?.status,
          response: error.response?.data,
          message: error.message,
        });
      } else {
        console.error('JobMatch API request failed', error);
      }
    }

    return Promise.reject(error);
  },
);

export default api;
