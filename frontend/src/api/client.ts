import axios from 'axios';
import { useAuthStore } from '../store/authStore';

// ✅ Always use env (no fallback to /api to avoid silent bugs)
const BASE_URL = import.meta.env.VITE_API_BASE_URL;

if (!BASE_URL) {
  console.error('❌ VITE_API_BASE_URL is NOT defined');
}

export const api = axios.create({
  baseURL: BASE_URL,
  timeout: 60000,
  withCredentials: true, // important for CORS consistency
});

// ================= REQUEST INTERCEPTOR =================
api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken;

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// ================= RESPONSE INTERCEPTOR =================
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // 🔁 Handle expired access token
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const refreshToken = useAuthStore.getState().refreshToken;

        if (!refreshToken) {
          throw new Error('No refresh token');
        }

        const res = await api.post('/auth/refresh', {
          refreshToken,
        });

        const { accessToken } = res.data.data;

        useAuthStore.getState().setTokens(accessToken, refreshToken);

        // Retry original request
        originalRequest.headers.Authorization = `Bearer ${accessToken}`;

        return api(originalRequest);
      } catch (err) {
        useAuthStore.getState().logout();
        window.location.href = '/login';
        return Promise.reject(err);
      }
    }

    return Promise.reject(error);
  }
);

// ================= AUTH APIs =================
export const authApi = {
  register: (data: { username: string; email: string; password: string }) =>
    api.post('/auth/register', data),

  login: (data: { usernameOrEmail: string; password: string }) =>
    api.post('/auth/login', data),

  logout: () => api.post('/auth/logout'),

  me: () => api.get('/auth/me'),
};

// ================= DOCUMENT APIs =================
export const documentApi = {
  upload: (file: File, onProgress?: (pct: number) => void) => {
    const form = new FormData();
    form.append('file', file);

    return api.post('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
  },

  list: (page = 0, size = 20) =>
    api.get(`/documents?page=${page}&size=${size}`),

  get: (id: number) => api.get(`/documents/${id}`),

  delete: (id: number) => api.delete(`/documents/${id}`),

  getTimestamps: (id: number, topic: string) =>
    api.get(`/documents/${id}/timestamps?topic=${encodeURIComponent(topic)}`),

  getStreamUrl: (id: number) => `${BASE_URL}/documents/${id}/stream`,
};

// ================= CHAT APIs =================
export const chatApi = {
  createSession: (data: { documentIds: number[]; title?: string }) =>
    api.post('/chat/sessions', data),

  listSessions: (page = 0, size = 20) =>
    api.get(`/chat/sessions?page=${page}&size=${size}`),

  getSession: (id: number) => api.get(`/chat/sessions/${id}`),

  sendMessage: (sessionId: number, content: string) =>
    api.post(`/chat/sessions/${sessionId}/messages`, { content }),

  deleteSession: (id: number) => api.delete(`/chat/sessions/${id}`),
};