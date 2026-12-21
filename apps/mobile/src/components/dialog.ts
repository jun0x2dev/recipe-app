import { Alert, Platform } from 'react-native';

// react-native-web의 Alert는 아무것도 하지 않아 웹은 브라우저 대화상자를 쓴다.
export function notify(title: string, message: string): void {
  if (Platform.OS === 'web') window.alert(message);
  else Alert.alert(title, message);
}

/** - 되돌리기 어려운 작업 전에 확인을 받는다. */
export function confirmAction(title: string, message: string, label: string, onConfirm: () => void): void {
  if (Platform.OS === 'web') {
    if (window.confirm(`${title}\n${message}`)) onConfirm();
    return;
  }
  Alert.alert(title, message, [
    { text: '취소', style: 'cancel' },
    { text: label, style: 'destructive', onPress: onConfirm },
  ]);
}
