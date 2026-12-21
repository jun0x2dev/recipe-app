let pendingRecipeId: string | null = null;

/** - 공유 링크로 들어온 레시피를 로그인 뒤 홈에서 열 수 있게 잠깐 맡아 둔다. */
export function keepPendingRecipe(id: string) {
  pendingRecipeId = id;
}

export function takePendingRecipe() {
  const id = pendingRecipeId;
  pendingRecipeId = null;
  return id;
}
