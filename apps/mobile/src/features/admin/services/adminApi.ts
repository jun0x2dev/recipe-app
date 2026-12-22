import { apiRequest } from '../../auth/services/apiRequest';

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
  const me = await apiRequest<{ role: string }>('/api/v1/users/me');
  return me.role === 'ADMIN';
}

export const fetchStats = (days: number) => apiRequest<Stats>(`/api/v1/admin/stats?days=${days}`);
export const fetchReports = async () => (await apiRequest<{ content: Report[] }>('/api/v1/admin/reports')).content;
export const fetchSuspendedUsers = () => apiRequest<SuspendedUser[]>('/api/v1/admin/users/suspended');
export const dismissReport = (id: number) => apiRequest<void>(`/api/v1/admin/reports/${id}`, 'DELETE');
export const takeDownRecipe = (id: number) => apiRequest<void>(`/api/v1/admin/recipes/${id}`, 'DELETE');
export const suspendUser = (id: number) => apiRequest<void>(`/api/v1/admin/users/${id}/suspend`, 'POST');
export const unsuspendUser = (id: number) => apiRequest<void>(`/api/v1/admin/users/${id}/suspend`, 'DELETE');

export type NewMenu = {
  name: string;
  cuisine: 'KOREAN' | 'CHINESE' | 'JAPANESE' | 'WESTERN' | 'SNACK';
  mainWay: 'COOK' | 'ORDER';
  breakfast: boolean;
  lunch: boolean;
  dinner: boolean;
  night: boolean;
};

export type CommentReport = {
  id: number;
  commentId: number;
  recipeId: number;
  recipeTitle: string;
  authorId: number;
  authorNickname: string;
  content: string;
  reason: Report['reason'];
  elapsedHours: number;
};

export const fetchCommentReports = async () =>
  (await apiRequest<{ content: CommentReport[] }>('/api/v1/admin/comment-reports')).content;
export const dismissCommentReport = (id: number) => apiRequest<void>(`/api/v1/admin/comment-reports/${id}`, 'DELETE');
export const takeDownComment = (id: number) => apiRequest<void>(`/api/v1/admin/comments/${id}`, 'DELETE');

export const addMenu = (menu: NewMenu) => apiRequest<void>('/api/v1/admin/menus', 'POST', menu);

