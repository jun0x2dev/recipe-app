import { authConfig } from './authConfig';
import { authFetch } from './session';

/**
 * - 로그인한 사용자의 계정과 데이터를 삭제한다.
 */
export async function deleteAccount(): Promise<void> {
  const response = await authFetch(`${authConfig.apiBaseUrl}/api/v1/users/me`, { method: 'DELETE' });

  if (!response.ok) {
    throw new Error('계정 삭제에 실패했습니다. 잠시 후 다시 시도해주세요.');
  }
}
