import { router, Stack, useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { ActivityIndicator, Pressable, Share, StyleSheet, Text, View } from 'react-native';

import { AppButton } from '../../../components/AppButton';
import { confirmAction, notify } from '../../../components/dialog';
import { Screen } from '../../../components/Screen';
import { useAppTheme } from '../../../theme/useAppTheme';
import { fetchGroup, GroupDetail, GroupRecipe, leaveGroup, removeFromGroup } from '../services/groupApi';

/**
 * - 그룹에 담긴 레시피와 멤버, 초대 코드를 보여준다.
 */
export function GroupScreen({ groupId }: { groupId: string }) {
  const theme = useAppTheme();
  const [group, setGroup] = useState<GroupDetail | null>(null);
  const [recipes, setRecipes] = useState<GroupRecipe[]>([]);
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  const load = useCallback(
    async (nextPage: number) => {
      try {
        const next = await fetchGroup(groupId, nextPage);
        setGroup(next);
        setPage(nextPage);
        setRecipes((current) => (nextPage === 0 ? next.recipes.content : [...current, ...next.recipes.content]));
      } catch (e) {
        setError(e instanceof Error ? e.message : '그룹을 불러오지 못했습니다.');
      }
    },
    [groupId],
  );

  useFocusEffect(
    useCallback(() => {
      load(0);
    }, [load]),
  );

  const run = async (action: () => Promise<void>, after: () => void) => {
    try {
      await action();
      after();
    } catch (e) {
      notify('처리 실패', e instanceof Error ? e.message : '다시 시도해주세요.');
    }
  };

  if (!group) {
    return (
      <Screen theme={theme}>
        {error ? <Text style={{ color: theme.textMuted }}>{error}</Text> : <ActivityIndicator color={theme.textMuted} />}
      </Screen>
    );
  }

  const soft = { backgroundColor: theme.surfaceMuted };

  return (
    <Screen theme={theme}>
      <Stack.Screen options={{ title: group.name }} />

      <View style={styles.invite}>
        <Text style={styles.inviteLabel}>초대 코드</Text>
        <Text selectable style={styles.code}>
          {group.inviteCode}
        </Text>
        <Pressable
          accessibilityRole="button"
          style={styles.inviteButton}
          onPress={() =>
            Share.share({
              message: `레시피를 같이 봐요. 설정 > 그룹에서 초대 코드 ${group.inviteCode} 를 입력해 주세요. (${group.name})`,
            }).catch(() => notify('초대 실패', '초대 코드를 직접 알려 주세요.'))
          }
        >
          <Text style={styles.inviteButtonText}>초대 보내기</Text>
        </Pressable>
      </View>

      <View style={styles.members}>
        {group.members.map((member) => (
          <Text key={member.userId} style={[styles.member, soft, { color: theme.text }]}>
            {member.nickname}
          </Text>
        ))}
      </View>

      <Text style={[styles.title, { color: theme.text }]}>함께 보는 레시피</Text>
      {recipes.length === 0 ? (
        <Text style={{ color: theme.textMuted }}>레시피 화면의 더보기에서 "그룹에 담기"를 눌러 담아 보세요.</Text>
      ) : null}
      {recipes.map((recipe) => (
        <View key={recipe.recipeId} style={[styles.recipe, soft]}>
          <Pressable
            accessibilityRole="button"
            style={styles.recipeText}
            onPress={() => router.push(`/recipes/${recipe.recipeId}`)}
          >
            <Text style={[styles.recipeTitle, { color: theme.text }]}>{recipe.title}</Text>
            <Text style={{ color: theme.textMuted }}>
              {recipe.addedByNickname}님이 담음{recipe.visibility === 'PRIVATE' ? ', 그룹에만 공개' : ''}
            </Text>
          </Pressable>
          {recipe.canRemove ? (
            <Pressable
              accessibilityRole="button"
              hitSlop={10}
              onPress={() =>
                confirmAction('그룹에서 뺄까요?', recipe.title, '빼기', () =>
                  run(() => removeFromGroup(group.id, recipe.recipeId), () => load(0)),
                )
              }
            >
              <Text style={{ color: theme.textMuted, fontWeight: '700' }}>빼기</Text>
            </Pressable>
          ) : null}
        </View>
      ))}
      {!group.recipes.last ? <AppButton label="더 보기" theme={theme} variant="secondary" onPress={() => load(page + 1)} /> : null}

      <Pressable
        accessibilityRole="button"
        style={styles.leave}
        onPress={() =>
          confirmAction(
            '그룹에서 나갈까요?',
            '내가 담은 레시피와 내 레시피가 이 그룹에서 빠집니다.',
            '나가기',
            () => run(() => leaveGroup(group.id), () => router.back()),
          )
        }
      >
        <Text style={{ color: theme.danger }}>그룹 나가기</Text>
      </Pressable>
    </Screen>
  );
}

const styles = StyleSheet.create({
  invite: { alignItems: 'center', backgroundColor: '#343D46', borderRadius: 20, gap: 8, padding: 20 },
  inviteLabel: { color: '#B8C0C8', fontSize: 13 },
  code: { color: '#C9CF4B', fontSize: 30, fontWeight: '800', letterSpacing: 4 },
  inviteButton: { backgroundColor: '#FFFFFF', borderRadius: 10, marginTop: 4, paddingHorizontal: 20, paddingVertical: 10 },
  inviteButtonText: { color: '#343D46', fontWeight: '700' },
  members: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  member: { borderRadius: 16, overflow: 'hidden', paddingHorizontal: 14, paddingVertical: 7 },
  title: { fontSize: 18, fontWeight: '700', marginTop: 8 },
  recipe: { alignItems: 'center', borderRadius: 16, flexDirection: 'row', gap: 12, padding: 16 },
  recipeText: { flex: 1, gap: 4 },
  recipeTitle: { fontSize: 16, fontWeight: '700' },
  leave: { alignItems: 'center', marginTop: 24, padding: 8 },
});
