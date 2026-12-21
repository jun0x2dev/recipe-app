import { Ionicons } from '@expo/vector-icons';
import * as Clipboard from 'expo-clipboard';
import { router } from 'expo-router';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Linking, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { DdongLottie } from '../../../components/DdongLottie';
import { notify } from '../../../components/dialog';
import { AppTheme, useAppTheme } from '../../../theme/useAppTheme';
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

// 검색어를 넘기는 공식 방법이 없어 앱만 연다. 비공식 주소라 실패하면 스토어로 보낸다.
const DELIVERY_APP_URL = 'coupangeats://';
const DELIVERY_STORE_URL = 'https://apps.apple.com/kr/app/id1445504255';

/**
 * - 오메추 화면이다. 메뉴를 하나 추천하고 해먹기 또는 배달앱으로 이어 준다.
 */
export function RecommendScreen() {
  const theme = useAppTheme();
  const styles = useMemo(() => createStyles(theme), [theme]);
  const { tokenResponse } = useAuth();
  const [cuisine, setCuisine] = useState<Cuisine | null>(null);
  const [menu, setMenu] = useState<Menu | null>(null);
  const [recipes, setRecipes] = useState<Recipe[] | null>(null);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const skipped = useRef<number[]>([]);
  // 늦게 도착한 이전 응답이 화면을 덮지 않게 한다.
  const latest = useRef(0);

  const load = useCallback(async (nextCuisine: Cuisine | null) => {
    const request = ++latest.current;
    setIsLoading(true);
    setRecipes(null);
    setError('');
    setCopied(false);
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

  const order = async () => {
    if (!menu || copied) return;
    recordMenuAction(menu.id, 'ORDER');
    const request = latest.current;
    try {
      await Clipboard.setStringAsync(menu.name);
      setCopied(true);
    } catch {
      // 복사에 실패해도 앱은 연다.
    }
    // 앱이 넘어가기 전에 동글이의 안내를 읽을 시간을 둔다. 그사이 다시 뽑았으면 열지 않는다.
    setTimeout(async () => {
      if (request !== latest.current) return;
      try {
        await Linking.openURL(DELIVERY_APP_URL);
      } catch {
        Linking.openURL(DELIVERY_STORE_URL).catch(() => notify('배달앱 열기', '배달앱을 열 수 없습니다.'));
      } finally {
        setCopied(false);
      }
    }, 1200);
  };

  const orderFirst = menu?.mainWay === 'ORDER';
  const speech = isLoading
    ? '뭐 먹지…'
    : !menu
      ? '앗, 못 골랐어'
      : copied
        ? `${menu.name} 복사했어!`
        : `오늘은 ${menu.name} 어때?`;

  // 잘못 누르지 않게 버튼 위치는 고정하고, 메뉴에 맞는 쪽의 색만 진하게 한다.
  const action = (label: string, onPress: () => void, isMain: boolean) => (
    <Pressable
      key={label}
      accessibilityRole="button"
      style={({ pressed }) => [styles.action, isMain && styles.actionMain, pressed && styles.pressed]}
      onPress={onPress}
    >
      <Text style={[styles.actionText, isMain && styles.actionTextMain]}>{label}</Text>
    </Pressable>
  );
  const cookAction = action('해먹기', cook, !orderFirst);
  const orderAction = action('배달앱 열기', order, orderFirst);

  return (
    <SafeAreaView edges={['top']} style={styles.safeArea}>
      <ScrollView contentContainerStyle={styles.content}>
        <Text style={styles.screenTitle}>오메추</Text>
        <View style={styles.filters}>
          {filters.map((filter) => {
            const selected = cuisine === filter.value;
            return (
              <Pressable
                key={filter.label}
                accessibilityRole="button"
                accessibilityState={{ selected }}
                style={[styles.chip, selected && styles.chipSelected]}
                onPress={() => setCuisine(filter.value)}
              >
                <Text style={[styles.chipText, selected && styles.chipTextSelected]}>{filter.label}</Text>
              </Pressable>
            );
          })}
        </View>

        {/* 레시피 목록이 없으면 동글이를 남는 공간 가운데에 둔다. */}
        <View style={recipes ? null : styles.stage}>
          <DdongLottie speechText={speech} style={styles.ddong} />

          {error ? <Text style={styles.note}>{error}</Text> : null}
        {copied ? <Text style={styles.note}>배달앱 검색창에 붙여넣어 주세요.</Text> : null}
          {!isLoading ? (
            <Pressable
              accessibilityRole="button"
              style={({ pressed }) => [styles.reroll, pressed && styles.pressed]}
              onPress={menu ? skip : () => load(cuisine)}
            >
              <Ionicons name="refresh" size={16} color={styles.rerollText.color} />
              <Text style={styles.rerollText}>{menu ? '다시 뽑기' : '다시 시도'}</Text>
            </Pressable>
          ) : null}
        </View>

        {recipes ? (
          <View style={styles.recipes}>
            {recipes.map((recipe) => (
              <Pressable
                key={recipe.id}
                accessibilityRole="button"
                style={styles.recipe}
                onPress={() => router.push(`/recipes/${recipe.id}`)}
              >
                <Text numberOfLines={1} style={styles.recipeText}>
                  {recipe.title}
                </Text>
                <Ionicons name="chevron-forward" size={18} color={styles.rerollText.color} />
              </Pressable>
            ))}
            {recipes.length === 0 ? <Text style={styles.note}>아직 저장된 레시피가 없어요.</Text> : null}
            <Pressable
              accessibilityRole="button"
              style={styles.recipe}
              onPress={() => router.push({ pathname: '/recipes/new', params: { query: menu?.name } })}
            >
              <Text style={styles.recipeText}>AI로 레시피 만들기</Text>
              <Ionicons name="sparkles-outline" size={18} color={styles.rerollText.color} />
            </Pressable>
          </View>
        ) : null}
      </ScrollView>

      {!isLoading && menu ? (
        <View style={styles.actions}>{[orderAction, cookAction]}</View>
      ) : null}
    </SafeAreaView>
  );
}

/** - 다른 화면(홈, 작성)의 색, 모서리, 버튼 높이를 따른다. */
function createStyles(theme: AppTheme) {
  const isDark = theme.mode === 'dark';
  const text = isDark ? theme.text : '#343D46';
  const soft = isDark ? theme.surfaceMuted : '#ECF0F4';
  const muted = '#838A90';

  return StyleSheet.create({
    safeArea: { backgroundColor: theme.background, flex: 1 },
    content: { flexGrow: 1, gap: 12, padding: 20, paddingBottom: 24 },
    stage: { flex: 1, gap: 12, justifyContent: 'center' },
    screenTitle: { color: text, fontSize: 22, fontWeight: '700', lineHeight: 31 },
    filters: { flexDirection: 'row', flexWrap: 'wrap', gap: 4 },
    chip: { borderRadius: 8, height: 34, justifyContent: 'center', paddingHorizontal: 12 },
    chipSelected: { backgroundColor: soft },
    chipText: { color: muted, fontSize: 14, fontWeight: '500' },
    chipTextSelected: { color: text },
    ddong: { height: 320, width: '100%' },
    note: { color: muted, fontSize: 14, textAlign: 'center' },
    reroll: {
      alignItems: 'center',
      alignSelf: 'center',
      backgroundColor: soft,
      borderRadius: 99,
      flexDirection: 'row',
      gap: 4,
      height: 44,
      paddingHorizontal: 20,
    },
    rerollText: { color: isDark ? '#A8B0B8' : '#646D74', fontSize: 16, fontWeight: '500' },
    recipes: { gap: 8, marginTop: 8 },
    recipe: {
      alignItems: 'center',
      backgroundColor: soft,
      borderRadius: 20,
      flexDirection: 'row',
      gap: 12,
      minHeight: 60,
      paddingHorizontal: 20,
    },
    recipeText: { color: text, flex: 1, fontSize: 16, fontWeight: '700' },
    actions: { flexDirection: 'row', gap: 8, paddingBottom: 16, paddingHorizontal: 20, paddingTop: 8 },
    action: {
      alignItems: 'center',
      backgroundColor: soft,
      borderRadius: 20,
      flex: 1,
      height: 60,
      justifyContent: 'center',
    },
    actionMain: { backgroundColor: isDark ? '#F7F8FA' : '#343D46' },
    actionText: { color: isDark ? '#A8B0B8' : '#646D74', fontSize: 18, fontWeight: '500' },
    actionTextMain: { color: isDark ? '#11141B' : '#FFFFFF' },
    pressed: { opacity: 0.78 },
  });
}
