export const BASE_URL = (import.meta.env.VITE_API_URL || 'http://localhost:3000').replace(/\/$/, '');

export async function adminRequest(path, options = {}) {
  const response = await fetch(`${BASE_URL}/admin/${path}`, {
    ...options,
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', 'X-Admin-Request': '1' },
  });
  if (!response.ok) {
    const data = await response.json().catch(() => ({}));
    const error = new Error(data.message || '관리자 서버에 연결하지 못했습니다.');
    error.status = response.status;
    throw error;
  }
  return response.status === 204 ? null : response.json();
}
