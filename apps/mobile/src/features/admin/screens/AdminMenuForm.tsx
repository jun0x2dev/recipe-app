import { useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';

import { AppButton } from '../../../components/AppButton';
import { notify } from '../../../components/dialog';
import { AppTheme } from '../../../theme/useAppTheme';
import { addMenu, NewMenu } from '../services/adminApi';

const cuisines: [NewMenu['cuisine'], string][] = [
  ['KOREAN', '한식'],
  ['CHINESE', '중식'],
  ['JAPANESE', '일식'],
  ['WESTERN', '양식'],
  ['SNACK', '분식'],
];
const ways: [NewMenu['mainWay'], string][] = [
  ['COOK', '주로 해 먹음'],
  ['ORDER', '주로 시켜 먹음'],
];
const times = [
  ['breakfast', '아침'],
  ['lunch', '점심'],
  ['dinner', '저녁'],
  ['night', '야식'],
] as const;

const empty: NewMenu = {
  name: '',
  cuisine: 'KOREAN',
  mainWay: 'COOK',
  breakfast: false,
  lunch: false,
  dinner: false,
  night: false,
};

/**
 * - 오메추 추천 후보를 추가하는 폼이다.
 */
export function AdminMenuForm({ theme }: { theme: AppTheme }) {
  const [menu, setMenu] = useState(empty);
  const [isSaving, setIsSaving] = useState(false);

  const save = async () => {
    setIsSaving(true);
    try {
      await addMenu(menu);
      notify('메뉴 추가', `${menu.name.trim()} 메뉴를 추가했습니다.`);
      setMenu(empty);
    } catch (error) {
      notify('추가 실패', error instanceof Error ? error.message : '메뉴를 추가하지 못했습니다.');
    } finally {
      setIsSaving(false);
    }
  };

  const chip = (label: string, selected: boolean, onPress: () => void) => (
    <Pressable
      key={label}
      accessibilityRole="button"
      accessibilityState={{ selected }}
      style={[styles.chip, { backgroundColor: selected ? theme.text : theme.surfaceMuted }]}
      onPress={onPress}
    >
      <Text style={{ color: selected ? theme.background : theme.textMuted }}>{label}</Text>
    </Pressable>
  );
  const title = (text: string) => <Text style={[styles.title, { color: theme.text }]}>{text}</Text>;

  return (
    <View style={styles.form}>
      <TextInput
        accessibilityLabel="메뉴 이름"
        maxLength={50}
        placeholder="메뉴 이름 (예: 마라샹궈)"
        placeholderTextColor={theme.textMuted}
        style={[styles.input, { backgroundColor: theme.input, color: theme.text }]}
        value={menu.name}
        onChangeText={(name) => setMenu({ ...menu, name })}
      />
      {title('종류')}
      <View style={styles.row}>
        {cuisines.map(([value, label]) => chip(label, menu.cuisine === value, () => setMenu({ ...menu, cuisine: value })))}
      </View>
      {title('먹는 방법')}
      <View style={styles.row}>
        {ways.map(([value, label]) => chip(label, menu.mainWay === value, () => setMenu({ ...menu, mainWay: value })))}
      </View>
      {title('시간대 (하나 이상)')}
      <View style={styles.row}>
        {times.map(([key, label]) => chip(label, menu[key], () => setMenu({ ...menu, [key]: !menu[key] })))}
      </View>
      <AppButton
        label="메뉴 추가"
        theme={theme}
        disabled={isSaving || !menu.name.trim() || !times.some(([key]) => menu[key])}
        onPress={save}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  form: { gap: 12 },
  input: { borderRadius: 14, fontSize: 16, minHeight: 50, paddingHorizontal: 16 },
  title: { fontSize: 15, fontWeight: '700', marginTop: 6 },
  row: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  chip: { borderRadius: 16, paddingHorizontal: 14, paddingVertical: 9 },
});
