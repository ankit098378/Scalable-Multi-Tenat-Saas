import axios, { type AxiosRequestConfig } from 'axios';

const baseURL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  error: string | null;
}

export const api = axios.create({ baseURL });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  const activeTenant = localStorage.getItem('activeTenantId');
  if (activeTenant) {
    config.headers['x-tenant-id'] = activeTenant;
  }
  return config;
});

/** Unwraps the { success, data, error } envelope and throws on failure. */
export async function request<T = unknown>(config: AxiosRequestConfig): Promise<T> {
  try {
    const res = await api.request<ApiResponse<T>>(config);
    const body = res.data;
    if (body && typeof body === 'object' && 'success' in body) {
      if (!body.success) {
        throw new Error(body.error ?? 'Request failed');
      }
      return body.data as T;
    }
    return body as unknown as T;
  } catch (err: any) {
    const message = err?.response?.data?.error ?? err?.message ?? 'Network error';
    throw new Error(message);
  }
}
