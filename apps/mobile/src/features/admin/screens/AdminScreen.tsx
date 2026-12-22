import { Ionicons } from '@expo/vector-icons';
import { router, useFocusEffect } from 'expo-router';
import { useCallback, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';

import { DdongLottie } from '../../../components/DdongLottie';
import { AppButton } from '../../../components/AppButton';
import { confirmAction, notify } from '../../../components/dialog';
import { Screen } from '../../../components/Screen';
import { AppTheme, useAppTheme } from '../../../theme/useAppTheme';
import {
  CommentReport,
  dismissCommentReport,
  dismissReport,
  fetchCommentReports,
  fetchReports,
  fetchStats,
  fetchSuspendedUsers,
  Report,
  Stats,
  suspendUser,
  SuspendedUser,
  takeDownComment,
  takeDownRecipe,
  unsuspendUser,
} from '../services/adminApi';
import { AdminMenuForm } from './AdminMenuForm';

type Tab = 'reports' | 'stats' | 'suspended' | 'menus';

const periods = [1, 7, 14, 30, 90];
const reasons = { SPAM: '광고·스팸', INAPPROPRIATE: '부적절한 내용', COPYRIGHT: '저작권 침해', OTHER: '기타' };
// 신고는 이 시간 안에 확인한다(Apple 사용자 콘텐츠 지침 대응).
const DEADLINE_HOURS = 24;

/**
 * - 관리자 화면이다. 기한이 있는 신고 처리를 먼저 보여주고, 현황과 정지 목록은 탭으로 나눈다.
 */
export function AdminScreen() {
  const theme = useAppTheme();
  const styles = useMemo(() => createStyles(theme), [theme]);
  const [tab, setTab] = useState<Tab>('reports');
  const [days, setDays] = useState(7);
  const [stats, setStats] = useState<Stats | null>(null);
  const [reports, setReports] = useState<Report[]>([]);
  const [commentReports, setCommentReports] = useState<CommentReport[]>([]);
  const [suspended, setSuspended] = useState<SuspendedUser[]>([]);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async () => {
    setFailed(false);
    try {
      const [nextStats, nextReports, nextCommentReports, nextSuspended] = await Promise.all([
        fetchStats(days),
        fetchReports(),
        fetchCommentReports(),
        fetchSuspendedUsers(),
      ]);
      setStats(nextStats);
      setReports(nextReports);
      setCommentReports(nextCommentReports);
      setSuspended(nextSuspended);
    } catch (error) {
      setFailed(true);
      notify('불러오기 실패', error instanceof Error ? error.message : '관리자 정보를 불러오지 못했습니다.');
    }
  }, [days]);

  // 레시피를 보고 돌아왔을 때도 새로 읽는다.
  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  const run = async (action: () => Promise<void>) => {
    try {
      await action();
    } catch (error) {
      notify('처리 실패', error instanceof Error ? error.message : '처리하지 못했습니다.');
    }
    load();
  };

  if (!stats) {
    return (
      <Screen theme={theme}>
        {failed ? (
          <AppButton label="다시 시도" theme={theme} variant="secondary" onPress={load} />
        ) : (
          <ActivityIndicator color={theme.textMuted} />
        )}
      </Screen>
    );
  }

  const tabs: { value: Tab; label: string }[] = [
    { value: 'reports', label: stats.pendingReports > 0 ? `신고 ${stats.pendingReports}` : '신고' },
    { value: 'stats', label: '현황' },
    { value: 'suspended', label: suspended.length > 0 ? `정지 ${suspended.length}` : '정지' },
    { value: 'menus', label: '메뉴' },
  ];

  // 막대는 가입자 대비 접속 비율이다.
  const visits: [string, number][] = [
    ['24시간', stats.activeToday],
    // 고정 항목과 같은 기간을 고르면 줄이 겹치므로 뺀다.
    ...(days === 1 || days === 30 ? [] : [[`${days}일`, stats.activeInPeriod] as [string, number]]),
    ['30일', stats.activeInMonth],
    ['누적', stats.activeEver],
  ];
  const totals: [string, number][] = [
    ['가입자', stats.members],
    [`${days}일 신규 가입`, stats.newInPeriod],
    ['레시피', stats.recipes],
  ];

  return (
    <Screen theme={theme}>
      <View style={styles.tabs}>
        {tabs.map(({ value, label }) => (
          <Pressable
            key={value}
            accessibilityRole="tab"
            accessibilityState={{ selected: tab === value }}
            style={[styles.tab, tab === value && styles.tabSelected]}
            onPress={() => setTab(value)}
          >
            <Text style={[styles.tabText, tab === value && styles.tabTextSelected]}>{label}</Text>
          </Pressable>
        ))}
      </View>

      {tab === 'reports' ? (
        <>
          {reports.length === 0 && commentReports.length === 0 ? (
            <>
              <DdongLottie speechText="처리할 신고가 없어!" style={styles.ddong} />
              <Text style={styles.note}>새 신고가 들어오면 여기에 표시됩니다.</Text>
            </>
          ) : null}
          {commentReports.map((report) => {
            const left = DEADLINE_HOURS - report.elapsedHours;
            return (
              <View key={`comment-${report.id}`} style={styles.card}>
                <View style={styles.cardHead}>
                  <Text numberOfLines={4} style={styles.cardTitle}>
                    “{report.content}”
                  </Text>
                  <Text style={[styles.deadline, left <= 6 && styles.deadlineUrgent]}>
                    {left > 0 ? `${left}시간 남음` : '기한 지남'}
                  </Text>
                </View>
                <Text style={styles.noteLeft}>
                  {report.authorNickname}님이 {report.recipeTitle}에 남긴 글, 신고 사유: {reasons[report.reason]}
                </Text>
                <View style={styles.actions}>
                  <Action label="문제없음" styles={styles} onPress={() => run(() => dismissCommentReport(report.id))} />
                  <Action
                    label="작성자 정지"
                    styles={styles}
                    onPress={() =>
                      confirmAction(
                        '작성자를 정지할까요?',
                        `${report.authorNickname}님의 로그인이 막히고 공개 레시피와 글이 숨겨집니다.`,
                        '정지',
                        () => run(() => suspendUser(report.authorId)),
                      )
                    }
                  />
                  <Action
                    label="삭제"
                    danger
                    styles={styles}
                    onPress={() =>
                      confirmAction('글을 삭제할까요?', report.content, '삭제', () =>
                        run(() => takeDownComment(report.commentId)),
                      )
                    }
                  />
                </View>
              </View>
            );
          })}
          {reports.map((report) => {
            const left = DEADLINE_HOURS - report.elapsedHours;
            return (
              <View key={report.id} style={styles.card}>
                <View style={styles.cardHead}>
                  <Text numberOfLines={2} style={styles.cardTitle}>
                    {report.recipeTitle}
                  </Text>
                  <Text style={[styles.deadline, left <= 6 && styles.deadlineUrgent]}>
                    {left > 0 ? `${left}시간 남음` : '기한 지남'}
                  </Text>
                </View>
                <Text style={styles.noteLeft}>
                  {report.authorNickname}님이 작성, 신고 사유: {reasons[report.reason]}
                </Text>
                <Pressable
                  accessibilityRole="link"
                  style={styles.open}
                  onPress={() => router.push(`/recipes/${report.recipeId}`)}
                >
                  <Text style={styles.openText}>레시피 내용 보기</Text>
                  <Ionicons name="chevron-forward" size={18} color={styles.openText.color} />
                </Pressable>
                <View style={styles.actions}>
                  <Action label="문제없음" styles={styles} onPress={() => run(() => dismissReport(report.id))} />
                  <Action
                    label="작성자 정지"
                    styles={styles}
                    onPress={() =>
                      confirmAction(
                        '작성자를 정지할까요?',
                        `${report.authorNickname}님의 로그인이 막히고 공개 레시피가 숨겨집니다.`,
                        '정지',
                        () => run(() => suspendUser(report.authorId)),
                      )
                    }
                  />
                  <Action
                    label="삭제"
                    danger
                    styles={styles}
                    onPress={() =>
                      confirmAction('레시피를 삭제할까요?', report.recipeTitle, '삭제', () =>
                        run(() => takeDownRecipe(report.recipeId)),
                      )
                    }
                  />
                </View>
              </View>
            );
          })}
        </>
      ) : null}

      {tab === 'stats' ? (
        <>
          <View style={styles.now}>
            <View>
              <Text style={styles.nowLabel}>지금 접속</Text>
              <Text style={styles.nowHint}>최근 5분 안에 사용한 사람</Text>
            </View>
            <Text style={styles.nowValue}>{stats.activeNow}</Text>
          </View>

          <View style={styles.periods}>
            {periods.map((period) => (
              <Pressable
                key={period}
                accessibilityRole="button"
                accessibilityState={{ selected: days === period }}
                style={[styles.period, days === period && styles.periodSelected]}
                onPress={() => setDays(period)}
              >
                <Text style={[styles.periodText, days === period && styles.tabTextSelected]}>{period}일</Text>
              </Pressable>
            ))}
          </View>

          <View style={styles.card}>
            <Text style={styles.section}>접속한 사람</Text>
            {visits.map(([label, value]) => (
              <View key={label} style={styles.barRow}>
                <Text style={styles.barLabel}>{label}</Text>
                <View style={styles.track}>
                  <View
                    style={[styles.bar, { width: `${stats.members ? Math.min(100, (value / stats.members) * 100) : 0}%` }]}
                  />
                </View>
                <Text style={styles.figure}>{value.toLocaleString()}</Text>
              </View>
            ))}
          </View>

          <View style={styles.card}>
            {totals.map(([label, value]) => (
              <View key={label} style={styles.totalRow}>
                <Text style={styles.totalLabel}>{label}</Text>
                <Text style={styles.figure}>{value.toLocaleString()}</Text>
              </View>
            ))}
          </View>
          <Text style={styles.note}>다운로드 수는 App Store Connect에서 확인합니다.</Text>
        </>
      ) : null}

      {tab === 'menus' ? <AdminMenuForm theme={theme} /> : null}

      {tab === 'suspended' ? (
        <>
          {suspended.length === 0 ? <Text style={styles.note}>정지한 사용자가 없습니다.</Text> : null}
          {suspended.map((user) => (
            <View key={user.userId} style={[styles.card, styles.userRow]}>
              <Text style={styles.cardTitle}>{user.nickname}</Text>
              <Pressable
                accessibilityRole="button"
                style={styles.period}
                onPress={() => run(() => unsuspendUser(user.userId))}
              >
                <Text style={styles.openText}>정지 해제</Text>
              </Pressable>
            </View>
          ))}
        </>
      ) : null}
    </Screen>
  );
}

function Action({
  label,
  danger,
  styles,
  onPress,
}: {
  label: string;
  danger?: boolean;
  styles: ReturnType<typeof createStyles>;
  onPress: () => void;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      style={({ pressed }) => [styles.action, danger && styles.actionDanger, pressed && styles.pressed]}
      onPress={onPress}
    >
      <Text style={[styles.actionText, danger && styles.actionTextDanger]}>{label}</Text>
    </Pressable>
  );
}

/** - 다른 화면의 색(#343D46, #ECF0F4, #C9CF4B)과 둥근 모서리를 따른다. */
function createStyles(theme: AppTheme) {
  const isDark = theme.mode === 'dark';
  const ink = isDark ? theme.text : '#343D46';
  const soft = isDark ? theme.surfaceMuted : '#ECF0F4';
  const raised = isDark ? theme.border : '#FFFFFF';
  const muted = '#838A90';

  return StyleSheet.create({
    tabs: { backgroundColor: soft, borderRadius: 12, flexDirection: 'row', padding: 4 },
    tab: { alignItems: 'center', borderRadius: 8, flex: 1, height: 36, justifyContent: 'center' },
    tabSelected: { backgroundColor: raised },
    tabText: { color: muted, fontSize: 14, fontWeight: '600' },
    tabTextSelected: { color: ink },
    ddong: { height: 280, width: '100%' },
    note: { color: muted, fontSize: 13, textAlign: 'center' },
    noteLeft: { color: muted, fontSize: 14 },
    card: { backgroundColor: soft, borderRadius: 20, gap: 12, padding: 18 },
    cardHead: { alignItems: 'flex-start', flexDirection: 'row', gap: 8, justifyContent: 'space-between' },
    cardTitle: { color: ink, flex: 1, fontSize: 18, fontWeight: '700' },
    deadline: {
      backgroundColor: raised,
      borderRadius: 99,
      color: ink,
      fontSize: 12,
      fontWeight: '700',
      overflow: 'hidden',
      paddingHorizontal: 10,
      paddingVertical: 5,
    },
    deadlineUrgent: { backgroundColor: theme.danger, color: '#FFFFFF' },
    open: {
      alignItems: 'center',
      backgroundColor: raised,
      borderRadius: 12,
      flexDirection: 'row',
      justifyContent: 'space-between',
      minHeight: 44,
      paddingHorizontal: 14,
    },
    openText: { color: ink, fontSize: 14, fontWeight: '600' },
    actions: { flexDirection: 'row', gap: 8 },
    action: {
      alignItems: 'center',
      backgroundColor: raised,
      borderRadius: 14,
      flex: 1,
      height: 48,
      justifyContent: 'center',
    },
    actionDanger: { backgroundColor: theme.danger },
    actionText: { color: ink, fontSize: 15, fontWeight: '600' },
    actionTextDanger: { color: '#FFFFFF' },
    pressed: { opacity: 0.78 },
    now: {
      alignItems: 'center',
      backgroundColor: isDark ? theme.surfaceMuted : '#343D46',
      borderRadius: 20,
      flexDirection: 'row',
      justifyContent: 'space-between',
      paddingHorizontal: 22,
      paddingVertical: 18,
    },
    nowLabel: { color: '#FFFFFF', fontSize: 18, fontWeight: '700' },
    nowHint: { color: '#B8C0C8', fontSize: 13, marginTop: 4 },
    nowValue: { color: '#C9CF4B', fontSize: 52, fontWeight: '800' },
    periods: { flexDirection: 'row', gap: 6 },
    period: { alignItems: 'center', borderRadius: 8, height: 34, justifyContent: 'center', paddingHorizontal: 14 },
    periodSelected: { backgroundColor: soft },
    periodText: { color: muted, fontSize: 14, fontWeight: '500' },
    section: { color: ink, fontSize: 16, fontWeight: '700' },
    barRow: { alignItems: 'center', flexDirection: 'row', gap: 12 },
    barLabel: { color: muted, fontSize: 14, width: 52 },
    track: { backgroundColor: raised, borderRadius: 99, flex: 1, height: 10, overflow: 'hidden' },
    bar: { backgroundColor: '#C9CF4B', borderRadius: 99, height: 10 },
    figure: { color: ink, fontSize: 18, fontVariant: ['tabular-nums'], fontWeight: '700', minWidth: 44, textAlign: 'right' },
    totalRow: { alignItems: 'center', flexDirection: 'row', justifyContent: 'space-between' },
    totalLabel: { color: muted, fontSize: 15 },
    userRow: { alignItems: 'center', flexDirection: 'row', justifyContent: 'space-between' },
  });
}
