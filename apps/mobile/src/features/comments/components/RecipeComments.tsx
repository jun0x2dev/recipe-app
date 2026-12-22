import { Ionicons } from '@expo/vector-icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';

import { confirmAction, notify } from '../../../components/dialog';
import { AppTheme } from '../../../theme/useAppTheme';
import { blockUser, ReportReason } from '../../recipes/services/moderationApi';
import {
  CommentList,
  CommentType,
  createComment,
  deleteComment,
  fetchComments,
  RecipeComment,
  reportComment,
  updateComment,
} from '../services/commentApi';

const typeLabels: Record<CommentType, string> = { REVIEW: '후기', COMMENT: '댓글', QUESTION: '질문' };
const placeholders: Record<CommentType, string> = {
  REVIEW: '만들어 보니 어땠나요?',
  COMMENT: '댓글을 남겨 주세요.',
  QUESTION: '작성자에게 궁금한 점을 물어보세요.',
};
const reasons: [ReportReason, string][] = [
  ['SPAM', '광고·스팸'],
  ['INAPPROPRIATE', '부적절한 내용'],
  ['COPYRIGHT', '저작권 침해'],
  ['OTHER', '기타'],
];

/**
 * - 공개 레시피의 별점, 후기, 댓글, 질문이다.
 */
export function RecipeComments({ recipeId, isOwner, theme }: { recipeId: string; isOwner: boolean; theme: AppTheme }) {
  const styles = useMemo(() => createStyles(theme), [theme]);
  const [data, setData] = useState<CommentList | null>(null);
  const [items, setItems] = useState<RecipeComment[]>([]);
  const [page, setPage] = useState(0);
  const [type, setType] = useState<CommentType>('COMMENT');
  const [rating, setRating] = useState(0);
  const [content, setContent] = useState('');
  const [editing, setEditing] = useState<RecipeComment | null>(null);
  const [reportingId, setReportingId] = useState<number | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const load = useCallback(
    async (nextPage: number) => {
      try {
        const next = await fetchComments(recipeId, nextPage);
        setData(next);
        setPage(nextPage);
        setItems((current) => (nextPage === 0 ? next.comments.content : [...current, ...next.comments.content]));
      } catch (error) {
        notify('불러오기 실패', error instanceof Error ? error.message : '댓글을 불러오지 못했습니다.');
      }
    },
    [recipeId],
  );

  useEffect(() => {
    load(0);
  }, [load]);

  const reset = () => {
    setEditing(null);
    setType('COMMENT');
    setRating(0);
    setContent('');
  };

  const run = async (action: () => Promise<void>, failure: string) => {
    try {
      await action();
      await load(0);
      return true;
    } catch (error) {
      notify(failure, error instanceof Error ? error.message : '다시 시도해주세요.');
      return false;
    }
  };

  const submit = async () => {
    setIsSaving(true);
    const input = { type, rating: type === 'REVIEW' ? rating : null, content: content.trim() };
    const saved = await run(() => (editing ? updateComment(editing.id, input) : createComment(recipeId, input)), '등록 실패');
    if (saved) reset();
    setIsSaving(false);
  };

  // 후기는 남의 레시피에 한 번만 쓴다.
  const types = (Object.keys(typeLabels) as CommentType[]).filter((value) =>
    editing ? value === editing.type : value !== 'REVIEW' || (!isOwner && !data?.myReview),
  );
  const canSubmit = !isSaving && content.trim().length > 0 && (type !== 'REVIEW' || rating > 0);

  return (
    <View style={styles.section}>
      <View style={styles.summary}>
        <Text style={styles.title}>후기와 질문</Text>
        {data && data.reviewCount > 0 ? (
          <View style={styles.row}>
            <Stars value={Math.round(data.averageRating ?? 0)} size={16} />
            <Text style={styles.average}>
              {data.averageRating?.toFixed(1)} ({data.reviewCount})
            </Text>
          </View>
        ) : (
          <Text style={styles.muted}>아직 후기가 없어요</Text>
        )}
      </View>

      <View style={styles.form}>
        <View style={styles.row}>
          {types.map((value) => (
            <Pressable
              key={value}
              accessibilityRole="button"
              accessibilityState={{ selected: type === value }}
              style={[styles.chip, type === value && styles.chipSelected]}
              onPress={() => setType(value)}
            >
              <Text style={[styles.chipText, type === value && styles.chipTextSelected]}>{typeLabels[value]}</Text>
            </Pressable>
          ))}
        </View>
        {type === 'REVIEW' ? <Stars value={rating} size={30} onChange={setRating} /> : null}
        <TextInput
          accessibilityLabel="내용"
          multiline
          maxLength={500}
          placeholder={placeholders[type]}
          placeholderTextColor={theme.textMuted}
          style={styles.input}
          value={content}
          onChangeText={setContent}
        />
        <View style={styles.formActions}>
          {editing ? <TextButton label="취소" styles={styles} onPress={reset} /> : null}
          <Pressable
            accessibilityRole="button"
            disabled={!canSubmit}
            style={[styles.submit, !canSubmit && styles.disabled]}
            onPress={submit}
          >
            <Text style={styles.submitText}>{editing ? '수정' : '등록'}</Text>
          </Pressable>
        </View>
      </View>

      {items.map((item) => (
        <View key={item.id} style={styles.item}>
          <View style={styles.row}>
            <Text style={styles.nickname}>{item.nickname}</Text>
            {item.byAuthor ? <Text style={[styles.badge, styles.badgeAuthor]}>작성자</Text> : null}
            {item.type === 'QUESTION' ? <Text style={styles.badge}>질문</Text> : null}
            {item.rating ? <Stars value={item.rating} size={13} /> : null}
          </View>
          <Text style={styles.content}>{item.content}</Text>
          <View style={styles.row}>
            <Text style={styles.muted}>{item.createdAt.slice(0, 10)}</Text>
            {item.mine ? (
              <>
                <TextButton
                  label="수정"
                  styles={styles}
                  onPress={() => {
                    setEditing(item);
                    setType(item.type);
                    setRating(item.rating ?? 0);
                    setContent(item.content);
                  }}
                />
                <TextButton
                  label="삭제"
                  styles={styles}
                  onPress={() =>
                    confirmAction('글을 삭제할까요?', item.content, '삭제', () =>
                      run(() => deleteComment(item.id), '삭제 실패'),
                    )
                  }
                />
              </>
            ) : (
              <>
                <TextButton
                  label="신고"
                  styles={styles}
                  onPress={() => setReportingId(reportingId === item.id ? null : item.id)}
                />
                <TextButton
                  label="차단"
                  styles={styles}
                  onPress={() =>
                    confirmAction(
                      '이 사용자를 차단할까요?',
                      `${item.nickname}님의 레시피와 글이 더 이상 보이지 않습니다.`,
                      '차단',
                      () => run(() => blockUser(String(item.userId)), '차단 실패'),
                    )
                  }
                />
              </>
            )}
          </View>
          {reportingId === item.id ? (
            <View style={styles.row}>
              {reasons.map(([reason, label]) => (
                <Pressable
                  key={reason}
                  accessibilityRole="button"
                  style={styles.chip}
                  onPress={async () => {
                    setReportingId(null);
                    if (await run(() => reportComment(item.id, reason), '신고 실패')) {
                      notify('신고 접수', '신고가 접수되었습니다. 검토 후 조치하겠습니다.');
                    }
                  }}
                >
                  <Text style={styles.chipText}>{label}</Text>
                </Pressable>
              ))}
            </View>
          ) : null}
        </View>
      ))}

      {data && !data.comments.last ? <TextButton label="더 보기" styles={styles} onPress={() => load(page + 1)} /> : null}
    </View>
  );
}

/** - onChange가 있으면 별점을 고르는 버튼이 된다. */
function Stars({ value, size, onChange }: { value: number; size: number; onChange?: (value: number) => void }) {
  return (
    <View style={{ flexDirection: 'row', gap: onChange ? 8 : 1 }}>
      {[1, 2, 3, 4, 5].map((star) => (
        <Pressable
          key={star}
          accessibilityRole={onChange ? 'button' : undefined}
          accessibilityLabel={onChange ? `별점 ${star}점` : undefined}
          disabled={!onChange}
          onPress={() => onChange?.(star)}
        >
          <Ionicons name={star <= value ? 'star' : 'star-outline'} size={size} color="#E8A600" />
        </Pressable>
      ))}
    </View>
  );
}

function TextButton({ label, styles, onPress }: { label: string; styles: ReturnType<typeof createStyles>; onPress: () => void }) {
  return (
    <Pressable accessibilityRole="button" hitSlop={10} onPress={onPress}>
      <Text style={styles.link}>{label}</Text>
    </Pressable>
  );
}

/** - 상세 화면의 색(#343D46, #ECF0F4)을 따른다. */
function createStyles(theme: AppTheme) {
  const isDark = theme.mode === 'dark';
  const ink = isDark ? theme.text : '#343D46';
  const soft = isDark ? theme.surfaceMuted : '#ECF0F4';
  const raised = isDark ? theme.border : '#FFFFFF';
  const muted = '#838A90';

  return StyleSheet.create({
    section: { gap: 14, marginTop: 28 },
    summary: { alignItems: 'center', flexDirection: 'row', justifyContent: 'space-between' },
    title: { color: ink, fontSize: 18, fontWeight: '700' },
    average: { color: ink, fontSize: 14, fontWeight: '700' },
    muted: { color: muted, fontSize: 12 },
    row: { alignItems: 'center', flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
    form: { backgroundColor: soft, borderRadius: 16, gap: 12, padding: 14 },
    chip: { backgroundColor: raised, borderRadius: 16, paddingHorizontal: 14, paddingVertical: 8 },
    chipSelected: { backgroundColor: ink },
    chipText: { color: muted, fontSize: 13, fontWeight: '600' },
    chipTextSelected: { color: isDark ? theme.background : '#FFFFFF' },
    input: { backgroundColor: raised, borderRadius: 12, color: ink, fontSize: 15, minHeight: 72, padding: 12, textAlignVertical: 'top' },
    formActions: { alignItems: 'center', flexDirection: 'row', gap: 16, justifyContent: 'flex-end' },
    submit: { backgroundColor: ink, borderRadius: 10, paddingHorizontal: 22, paddingVertical: 10 },
    submitText: { color: isDark ? theme.background : '#FFFFFF', fontWeight: '700' },
    disabled: { opacity: 0.35 },
    item: { borderBottomColor: soft, borderBottomWidth: 1, gap: 6, paddingBottom: 12 },
    nickname: { color: ink, fontSize: 14, fontWeight: '700' },
    badge: { backgroundColor: soft, borderRadius: 6, color: ink, fontSize: 11, fontWeight: '700', overflow: 'hidden', paddingHorizontal: 6, paddingVertical: 2 },
    badgeAuthor: { backgroundColor: '#C9CF4B', color: '#343D46' },
    content: { color: ink, fontSize: 15, lineHeight: 22 },
    link: { color: muted, fontSize: 12, fontWeight: '700' },
  });
}
