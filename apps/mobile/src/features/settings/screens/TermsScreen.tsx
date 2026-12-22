import { StyleSheet, Text, View } from 'react-native';

import { Screen } from '../../../components/Screen';
import { useAppTheme } from '../../../theme/useAppTheme';

export const CONTACT_EMAIL = 'jun0x2.dev@gmail.com';

// 초안이다. 출시 전에 내용을 검토하고 시행일을 적는다.
const sections = [
  {
    title: '이용약관',
    body:
      '· 광고, 욕설, 음란물, 타인의 권리를 침해하는 내용은 올릴 수 없습니다. 이런 게시물과 이용자는 용납하지 않습니다.\n' +
      '· 신고된 게시물은 24시간 안에 확인해 삭제할 수 있고, 올린 사람의 이용을 제한할 수 있습니다.\n' +
      '· 공개한 레시피는 다른 이용자가 볼 수 있습니다. 남의 글을 옮긴 레시피는 공개하지 마세요.\n' +
      '· AI가 만든 레시피는 정확하지 않을 수 있습니다. 알레르기와 조리 안전은 직접 확인하세요.',
  },
  {
    title: '개인정보 처리방침',
    body:
      '· 수집: 소셜 계정의 식별값, 이메일, 닉네임, 프로필 사진, 작성한 레시피, 좋아요, 별점·후기·댓글·질문, 그룹 참여와 담은 레시피, 신고와 차단 기록, 메뉴 추천에서 넘기거나 고른 기록, 마지막 접속 시각\n' +
      '· 목적: 로그인과 서비스 제공, 부적절한 게시물 처리, 이용 통계\n' +
      '· 비공개 레시피를 그룹에 담으면 그 그룹 멤버가 볼 수 있습니다.\n' +
      '· 공개 레시피의 제목과 설명은 공유 링크를 통해 로그인 없이 볼 수 있습니다.\n' +
      '· AI 작성에 입력한 요리 이름, 링크, 이미지는 자체 서버에서 처리합니다. 이미지는 저장하지 않습니다.\n' +
      '· 설정의 계정 삭제를 누르면 계정 정보와 작성한 레시피를 삭제합니다.',
  },
  {
    title: '문의',
    body: CONTACT_EMAIL,
  },
];

/**
 * - 이용약관, 개인정보 처리방침, 문의처를 보여준다. 로그인 전에도 볼 수 있다.
 */
export function TermsScreen() {
  const theme = useAppTheme();

  return (
    <Screen theme={theme}>
      {sections.map((section) => (
        <View key={section.title} style={styles.section}>
          <Text style={[styles.title, { color: theme.text }]}>{section.title}</Text>
          <Text selectable style={[styles.body, { color: theme.textMuted }]}>
            {section.body}
          </Text>
        </View>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  section: {
    gap: 8,
  },
  title: {
    fontSize: 18,
    fontWeight: '800',
  },
  body: {
    fontSize: 14,
    lineHeight: 22,
  },
});
