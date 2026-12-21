import { useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { notify } from '../../../components/dialog';
import { Screen } from '../../../components/Screen';
import { useAppTheme } from '../../../theme/useAppTheme';
import { BlockedUser, fetchBlockedUsers, unblockUser } from '../../recipes/services/moderationApi';

/**
 * - 차단한 사용자 목록과 차단 해제 화면이다.
 */
export function BlockedUsersScreen() {
  const theme = useAppTheme();
  const [users, setUsers] = useState<BlockedUser[] | null>(null);

  useFocusEffect(
    useCallback(() => {
      fetchBlockedUsers()
        .then(setUsers)
        .catch(() => notify('차단 목록', '목록을 불러오지 못했습니다.'));
    }, []),
  );

  const handleUnblock = async (userId: number) => {
    try {
      await unblockUser(userId);
      setUsers((previous) => previous?.filter((user) => user.userId !== userId) ?? null);
    } catch {
      notify('차단 해제', '차단을 해제하지 못했습니다.');
    }
  };

  return (
    <Screen theme={theme}>
      {users?.length === 0 ? (
        <Text style={[styles.empty, { color: theme.textMuted }]}>차단한 사용자가 없습니다.</Text>
      ) : null}
      {users?.map((user) => (
        <View key={user.userId} style={[styles.row, { backgroundColor: theme.surfaceMuted }]}>
          <Text style={[styles.name, { color: theme.text }]}>{user.nickname}</Text>
          <Pressable accessibilityRole="button" hitSlop={12} onPress={() => handleUnblock(user.userId)}>
            <Text style={[styles.action, { color: theme.danger }]}>차단 해제</Text>
          </Pressable>
        </View>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  empty: {
    fontSize: 15,
    marginTop: 40,
    textAlign: 'center',
  },
  row: {
    alignItems: 'center',
    borderRadius: 14,
    flexDirection: 'row',
    justifyContent: 'space-between',
    padding: 16,
  },
  name: {
    fontSize: 16,
    fontWeight: '800',
  },
  action: {
    fontSize: 14,
    fontWeight: '700',
  },
});
