import { router, useLocalSearchParams } from 'expo-router';
import { useEffect } from 'react';

import { keepPendingRecipe } from '../../src/features/recipes/services/pendingLink';

/**
 * - 공유 링크(/r/{id})의 입구다. 홈으로 보낸 뒤 레시피를 열어, 뒤로 가기와 로그인이 평소처럼 동작한다.
 */
export default function SharedRecipeRoute() {
  const { id } = useLocalSearchParams<{ id: string }>();

  useEffect(() => {
    if (/^\d+$/.test(id)) keepPendingRecipe(id);
    router.replace('/');
  }, [id]);

  return null;
}
