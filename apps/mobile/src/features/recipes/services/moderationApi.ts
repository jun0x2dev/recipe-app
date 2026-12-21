import { authConfig } from '../../auth/services/authConfig';
import { authFetch } from '../../auth/services/session';
import { ApiResponse } from '../../auth/types/auth';

export type ReportReason = 'SPAM' | 'INAPPROPRIATE' | 'COPYRIGHT' | 'OTHER';

export type BlockedUser = { userId: number; nickname: string };

export async function reportRecipe(recipeId: string, reason: ReportReason): Promise<void> {
  await request(`/api/v1/recipes/${recipeId}/report`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ reason }),
  });
}

export async function blockUser(userId: string): Promise<void> {
  await request(`/api/v1/users/${userId}/block`, { method: 'POST' });
}

export async function unblockUser(userId: number): Promise<void> {
  await request(`/api/v1/users/${userId}/block`, { method: 'DELETE' });
}

export async function fetchBlockedUsers(): Promise<BlockedUser[]> {
  const response = await request('/api/v1/users/me/blocks');
  return ((await response.json()) as ApiResponse<BlockedUser[]>).data ?? [];
}

async function request(path: string, init?: RequestInit): Promise<Response> {
  const response = await authFetch(`${authConfig.apiBaseUrl}${path}`, init);

  if (!response.ok) {
    const body = (await response.json().catch(() => null)) as ApiResponse<never> | null;
    throw new Error(body?.error?.message ?? '요청 처리 중 오류가 발생했습니다.');
  }
  return response;
}
