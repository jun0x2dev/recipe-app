import { Ionicons } from '@expo/vector-icons';
import { router, useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';

import { AppButton } from '../../../components/AppButton';
import { DdongLottie } from '../../../components/DdongLottie';
import { notify } from '../../../components/dialog';
import { Screen } from '../../../components/Screen';
import { useAppTheme } from '../../../theme/useAppTheme';
import { createGroup, fetchGroups, GroupSummary, joinGroup } from '../services/groupApi';

/**
 * - 내 그룹 목록이다. 새로 만들거나 초대 코드로 들어간다.
 */
export function GroupsScreen() {
  const theme = useAppTheme();
  const [groups, setGroups] = useState<GroupSummary[] | null>(null);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [isBusy, setIsBusy] = useState(false);

  useFocusEffect(
    useCallback(() => {
      fetchGroups()
        .then(setGroups)
        .catch((error) => notify('불러오기 실패', error.message));
    }, []),
  );

  const enter = async (action: () => Promise<number>, failure: string) => {
    setIsBusy(true);
    try {
      const id = await action();
      setName('');
      setCode('');
      router.push(`/groups/${id}`);
    } catch (error) {
      notify(failure, error instanceof Error ? error.message : '다시 시도해주세요.');
    } finally {
      setIsBusy(false);
    }
  };

  const inputStyle = [styles.input, { backgroundColor: theme.input, color: theme.text }];

  return (
    <Screen theme={theme}>
      {groups?.length === 0 ? (
        <DdongLottie speechText="같이 볼 사람을 불러 봐!" style={styles.ddong} />
      ) : null}
      {groups?.map((group) => (
        <Pressable
          key={group.id}
          accessibilityRole="button"
          style={[styles.group, { backgroundColor: theme.surfaceMuted }]}
          onPress={() => router.push(`/groups/${group.id}`)}
        >
          <View style={styles.groupText}>
            <Text style={[styles.name, { color: theme.text }]}>{group.name}</Text>
            <Text style={{ color: theme.textMuted }}>{group.memberCount}명</Text>
          </View>
          <Ionicons name="chevron-forward" size={20} color={theme.textMuted} />
        </Pressable>
      ))}

      <Text style={[styles.title, { color: theme.text }]}>새 그룹 만들기</Text>
      <TextInput
        accessibilityLabel="그룹 이름"
        maxLength={30}
        placeholder="그룹 이름 (예: 우리집 저녁)"
        placeholderTextColor={theme.textMuted}
        style={inputStyle}
        value={name}
        onChangeText={setName}
      />
      <AppButton label="만들기" theme={theme} disabled={isBusy || !name.trim()} onPress={() => enter(() => createGroup(name), '만들기 실패')} />

      <Text style={[styles.title, { color: theme.text }]}>초대받았다면</Text>
      <TextInput
        accessibilityLabel="초대 코드"
        autoCapitalize="characters"
        autoCorrect={false}
        maxLength={8}
        placeholder="초대 코드 8자리"
        placeholderTextColor={theme.textMuted}
        style={inputStyle}
        value={code}
        onChangeText={setCode}
      />
      <AppButton
        label="들어가기"
        theme={theme}
        variant="secondary"
        disabled={isBusy || code.trim().length !== 8}
        onPress={() => enter(() => joinGroup(code), '들어가기 실패')}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  ddong: { height: 260, width: '100%' },
  group: { alignItems: 'center', borderRadius: 20, flexDirection: 'row', justifyContent: 'space-between', padding: 18 },
  groupText: { flex: 1, gap: 4 },
  name: { fontSize: 18, fontWeight: '700' },
  title: { fontSize: 16, fontWeight: '700', marginTop: 16 },
  input: { borderRadius: 14, fontSize: 16, minHeight: 50, paddingHorizontal: 16 },
});
