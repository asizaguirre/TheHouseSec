const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';
export function token() { return localStorage.getItem('ths_token'); }
export async function api(path, options = {}) {
  const res = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json',
      ...(token() ? { Authorization: `Bearer ${token()}` } : {}), ...(options.headers || {}) },
  });
  if (res.status === 401) { localStorage.removeItem('ths_token'); window.dispatchEvent(new Event('ths:logout')); }
  if (!res.ok) throw new Error((await res.text()) || `HTTP ${res.status}`);
  return res.status === 204 ? null : res.json();
}
export async function apiBlob(path) {
  const res = await fetch(`${API_URL}${path}`, { headers: { Authorization: `Bearer ${token()}` } });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return res.blob();
}
export { API_URL };
