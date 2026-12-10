import axios from 'axios';

export const API_URL = import.meta.env.VITE_API_URL || '';
const TOKEN_KEY = 'arusuvai_token';
const USER_KEY = 'arusuvai_user';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  getUser: () => {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY));
    } catch {
      return null;
    }
  },
  setUser: (user) => localStorage.setItem(USER_KEY, JSON.stringify(user)),
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },
};

const api = axios.create({ baseURL: API_URL, timeout: 20000 });

api.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    // A 401 on a request that carried a token means the session expired or the account was deactivated.
    if (error.response?.status === 401 && tokenStore.get()) {
      tokenStore.clear();
      window.dispatchEvent(new Event('arusuvai:session-expired'));
    }
    return Promise.reject(error);
  },
);

/** Turns any failed request into a message that is safe to show to the user. */
export function errorMessage(error) {
  if (error?.response?.data?.message) return error.response.data.message;
  if (error?.code === 'ECONNABORTED') return 'The server took too long to respond. Please try again.';
  if (error?.request && !error.response) return 'Cannot reach the server. Check that the backend is running.';
  return 'Something went wrong. Please try again.';
}

/** Field level validation messages from the backend (400 responses), if any. */
export function fieldErrors(error) {
  return error?.response?.data?.fieldErrors || {};
}

/** Uploaded images are served by the API, so relative /uploads paths need the API origin in production. */
export function assetUrl(url) {
  if (!url) return null;
  return url.startsWith('/uploads') ? `${API_URL}${url}` : url;
}

export default api;
