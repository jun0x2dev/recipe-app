import { authConfig } from '../../auth/services/authConfig';
import { authFetch } from '../../auth/services/session';
import { ApiResponse } from '../../auth/types/auth';

export type Cuisine = 'KOREAN' | 'CHINESE' | 'JAPANESE' | 'WESTERN' | 'SNACK';
export type MenuAction = 'SKIP' | 'COOK' | 'ORDER';
export type Menu = { id: number; name: string; cuisine: Cuisine; mainWay: 'COOK' | 'ORDER' };

export async function recommendMenu(cuisine: Cuisine | null, exclude: number[]): Promise<Menu> {
  const params = [...(cuisine ? [`cuisine=${cuisine}`] : []), ...exclude.map((id) => `exclude=${id}`)];
  const response = await authFetch(`${authConfig.apiBaseUrl}/api/v1/menus/recommend?${params.join('&')}`);
  const body = (await response.json().catch(() => null)) as ApiResponse<Menu> | null;

  if (!response.ok || !body?.data) {
    throw new Error(body?.error?.message ?? '메뉴를 불러오지 못했습니다.');
  }
  return body.data;
}

/** 기록에 실패해도 추천은 계속 쓸 수 있어야 하므로 오류를 무시한다. */
export function recordMenuAction(menuId: number, action: MenuAction): void {
  authFetch(`${authConfig.apiBaseUrl}/api/v1/menus/${menuId}/events`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ action }),
  }).catch(() => {});
}
