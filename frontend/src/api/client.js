import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 20000,
});

api.interceptors.request.use((config) => {
  const activeUserId = localStorage.getItem('placetrackUserId');
  if (activeUserId) config.headers['X-User-Id'] = activeUserId;
  return config;
});

export function errorMessage(error) {
  const data = error?.response?.data;
  if (data?.reasons?.length) return `${data.message || 'Request failed'}: ${data.reasons.join('; ')}`;
  if (data?.fieldErrors) return Object.values(data.fieldErrors).join(' ');
  return data?.message || error?.message || 'Something went wrong. Please try again.';
}

export default api;
