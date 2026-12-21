import { router } from 'expo-router';
import { useCallback, useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Linking, Pressable, StyleSheet, Text, View } from 'react-native';

import { AppButton } from '../../../components/AppButton';
import { notify } from '../../../components/dialog';
import { Screen } from '../../../components/Screen';
import { useAppTheme } from '../../../theme/useAppTheme';
import { useAuth } from '../../auth/AuthContext';
import { fetchMyRecipes, fetchPublicRecipes } from '../../recipes/services/recipeApi';
import { Recipe } from '../../recipes/types/recipe';
import { Cuisine, Menu, recommendMenu, recordMenuAction } from '../services/menuApi';

const filters: { value: Cuisine | null; label: string }[] = [
  { value: null, label: '전체' },
  { value: 'KOREAN', label: '한식' },
  { value: 'CHINESE', label: '중식' },
  { value: 'JAPANESE', label: '일식' },
  { value: 'WESTERN', label: '양식' },
  { value: 'SNACK', label: '분식' },
];

/**
 * - 오메추 화면이다. 메뉴를 하나 추천하고 해먹기 또는 시켜먹기로 이어 준다.
 */
export function RecommendScreen() {
  const theme = useAppTheme();
  const { tokenResponse } = useAuth();
  const [cuisine, setCuisine] = useState<Cuisine | null>(null);
  const [menu, setMenu] = useState<Menu | null>(null);
  const [recipes, setRecipes] = useState<Recipe[] | null>(null);
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const skipped = useRef<number[]>([]);
  // 늦게 도착한 이전 응답이 화면을 덮지 않게 한다.
  const latest = useRef(0);

  const load = useCallback(async (nextCuisine: Cuisine | null) => {
    const request = ++latest.current;
    setIsLoading(true);
    setRecipes(null);
    setError('');
    try {
      const next = await recommendMenu(nextCuisine, skipped.current.slice(-20));
      if (request === latest.current) setMenu(next);
    } catch (e) {
      if (request !== latest.current) return;
      setMenu(null);
      setError(e instanceof Error ? e.message : '메뉴를 불러오지 못했습니다.');
    } finally {
      if (request === latest.current) setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    load(cuisine);
  }, [cuisine, load]);

  const skip = () => {
    if (menu) {
      recordMenuAction(menu.id, 'SKIP');
      skipped.current.push(menu.id);
    }
    load(cuisine);
  };

  const cook = async () => {
    const token = tokenResponse?.accessToken;
    if (!menu || !token) return;
    recordMenuAction(menu.id, 'COOK');
    const request = latest.current;
    try {
      const params = { keyword: menu.name, size: 3 };
      const [mine, shared] = await Promise.all([fetchMyRecipes(token, params), fetchPublicRecipes(token, params)]);
      const found = [...mine.content, ...shared.content];
      if (request === latest.current) {
        setRecipes(found.filter((recipe, index) => found.findIndex((other) => other.id === recipe.id) === index));
      }
    } catch (e) {
      notify('해먹기', e instanceof Error ? e.message : '레시피를 불러오지 못했습니다.');
    }
  };

  const order = () => {
    if (!menu) return;
    recordMenuAction(menu.id, 'ORDER');
    Linking.openURL(`https://map.naver.com/p/search/${encodeURIComponent(menu.name)}`).catch(() =>
      notify('시켜먹기', '지도를 열 수 없습니다.'),
    );
  };

  const orderFirst = menu?.mainWay === 'ORDER';
  const cookButton = (
    <AppButton key="cook" label="해먹기" theme={theme} variant={orderFirst ? 'secondary' : undefined} onPress={cook} />
  );
  const orderButton = (
    <AppButton key="order" label="시켜먹기" theme={theme} variant={orderFirst ? undefined : 'secondary'} onPress={order} />
  );

  return (
    <Screen theme={theme}>
      <View style={styles.filters}>
        {filters.map((filter) => (
          <Pressable
            key={filter.label}
            accessibilityRole="button"
            accessibilityState={{ selected: cuisine === filter.value }}
            style={[styles.chip, { backgroundColor: cuisine === filter.value ? theme.text : theme.surfaceMuted }]}
            onPress={() => setCuisine(filter.value)}
          >
            <Text style={{ color: cuisine === filter.value ? theme.background : theme.textMuted }}>{filter.label}</Text>
          </Pressable>
        ))}
      </View>

      {isLoading ? <ActivityIndicator color={theme.textMuted} /> : null}
      {error ? (
        <>
          <Text style={[styles.note, { color: theme.textMuted }]}>{error}</Text>
          <AppButton label="다시 시도" theme={theme} variant="secondary" onPress={() => load(cuisine)} />
        </>
      ) : null}

      {!isLoading && menu ? (
        <>
          <Text style={[styles.title, { color: theme.text }]}>오늘의 메뉴{'\n'}{menu.name}</Text>
          {orderFirst ? [orderButton, cookButton] : [cookButton, orderButton]}
          <Pressable accessibilityRole="button" onPress={skip}>
            <Text style={[styles.note, { color: theme.textMuted }]}>다시 뽑기</Text>
          </Pressable>
        </>
      ) : null}

      {recipes ? (
        <View style={styles.recipes}>
          {recipes.map((recipe) => (
            <Pressable
              key={recipe.id}
              accessibilityRole="button"
              style={[styles.recipe, { backgroundColor: theme.surfaceMuted }]}
              onPress={() => router.push(`/recipes/${recipe.id}`)}
            >
              <Text style={{ color: theme.text }}>{recipe.title}</Text>
            </Pressable>
          ))}
          {recipes.length === 0 ? (
            <Text style={[styles.note, { color: theme.textMuted }]}>아직 저장된 레시피가 없어요.</Text>
          ) : null}
          <AppButton
            label="AI로 레시피 만들기"
            theme={theme}
            variant="secondary"
            onPress={() => router.push({ pathname: '/recipes/new', params: { query: menu?.name } })}
          />
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  filters: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  chip: {
    borderRadius: 16,
    paddingHorizontal: 14,
    paddingVertical: 8,
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    lineHeight: 42,
    marginVertical: 24,
    textAlign: 'center',
  },
  note: {
    fontSize: 14,
    textAlign: 'center',
  },
  recipes: {
    gap: 8,
  },
  recipe: {
    borderRadius: 12,
    padding: 16,
  },
});
