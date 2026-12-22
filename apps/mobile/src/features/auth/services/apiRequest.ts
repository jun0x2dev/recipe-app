import { ApiResponse } from '../types/auth';
import { authConfig } from './authConfig';
import { authFetch } from './session';

/**
 * - 로그인이 필요한 API를 호출하고 data만 돌려준다. 실패하면 서버의 안내 문구를 던진다.
 */
export async function apiRequest<T>(path: string, method = 'GET', payload?: unknown): Promise<T> {
  const response = await authFetch(`${authConfig.apiBaseUrl}${path}`, {
    method,
    headers: payload ? { 'Content-Type': 'application/json' } : undefined,
    body: payload ? JSON.stringify(payload) : undefined,
  });
  const body = (await response.json().catch(() => null)) as ApiResponse<T> | null;

  if (!response.ok) {
    throw new Error(body?.error?.message ?? '요청 처리 중 오류가 발생했습니다.');
  }
  return body?.data as T;
}
