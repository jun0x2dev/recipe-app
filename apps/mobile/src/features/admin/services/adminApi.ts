import { authConfig } from '../../auth/services/authConfig';
import { authFetch } from '../../auth/services/session';
import { ApiResponse } from '../../auth/types/auth';

export type Stats = {
  activeNow: number;
  activeToday: number;
  activeInPeriod: number;
  activeInMonth: number;
  activeEver: number;
  members: number;
  newInPeriod: number;
  recipes: number;
  pendingReports: number;
};

export type Report = {
  id: number;
  recipeId: number;
  recipeTitle: string;
  authorId: number;
  authorNickname: string;
  reason: 'SPAM' | 'INAPPROPRIATE' | 'COPYRIGHT' | 'OTHER';
  elapsedHours: number;
};

export type SuspendedUser = { userId: number; nickname: string };

/** - 관리자 메뉴를 보여줄지 정한다. 권한 검사는 서버가 한다. */
export async function fetchIsAdmin(): Promise<boolean> {
  const me = await request<{ role: string }>('/api/v1/users/me');
  return me.role === 'ADMIN';
}

export const fetchStats = (days: number) => request<Stats>(`/api/v1/admin/stats?days=${days}`);
export const fetchReports = async () => (await request<{ content: Report[] }>('/api/v1/admin/reports')).content;
export const fetchSuspendedUsers = () => request<SuspendedUser[]>('/api/v1/admin/users/suspended');
export const dismissReport = (id: number) => request<void>(`/api/v1/admin/reports/${id}`, 'DELETE');
export const takeDownRecipe = (id: number) => request<void>(`/api/v1/admin/recipes/${id}`, 'DELETE');
export const suspendUser = (id: number) => request<void>(`/api/v1/admin/users/${id}/suspend`, 'POST');
export const unsuspendUser = (id: number) => request<void>(`/api/v1/admin/users/${id}/suspend`, 'DELETE');

export type NewMenu = {
  name: string;
  cuisine: 'KOREAN' | 'CHINESE' | 'JAPANESE' | 'WESTERN' | 'SNACK';
  mainWay: 'COOK' | 'ORDER';
  breakfast: boolean;
  lunch: boolean;
  dinner: boolean;
  night: boolean;
};

export const addMenu = (menu: NewMenu) => request<void>('/api/v1/admin/menus', 'POST', menu);

async function request<T>(path: string, method = 'GET', payload?: unknown): Promise<T> {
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
