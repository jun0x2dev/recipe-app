import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

import { ApiResponse, LoginProvider, TokenResponse } from '../types/auth';
import { authConfig } from './authConfig';

/**
 * - 로그인 세션(토큰 쌍)의 저장, 복원, 재발급, 폐기를 담당한다.
 * - 화면이 들고 있는 access token은 오래된 값일 수 있으므로 API 호출은 authFetch를 거친다.
 */
export type Session = {
  tokens: TokenResponse;
  provider: LoginProvider;
};

const SESSION_KEY = 'authSession';

// ponytail: 웹은 개발 확인용이라 localStorage를 쓴다. 웹을 배포하게 되면 HttpOnly 쿠키로 바꾼다.
const storage =
  Platform.OS === 'web'
    ? {
        get: async () => localStorage.getItem(SESSION_KEY),
        set: async (value: string) => localStorage.setItem(SESSION_KEY, value),
        remove: async () => localStorage.removeItem(SESSION_KEY),
      }
    : {
        get: () => SecureStore.getItemAsync(SESSION_KEY),
        set: (value: string) => SecureStore.setItemAsync(SESSION_KEY, value),
        remove: () => SecureStore.deleteItemAsync(SESSION_KEY),
      };

let session: Session | null = null;
let refreshing: Promise<void> | null = null;
let expiredListener: (() => void) | null = null;

/** - 앱 시작 시 저장된 세션을 복원한다. 읽을 수 없으면 로그아웃 상태로 시작한다. */
export async function restoreSession(): Promise<Session | null> {
  try {
    const stored = await storage.get();
    session = stored ? (JSON.parse(stored) as Session) : null;
  } catch {
    session = null;
  }
  return session;
}

export async function saveSession(next: Session): Promise<void> {
  session = next;
  await storage.set(JSON.stringify(next));
}

/** - 기기의 세션을 지우고 서버의 refresh token을 폐기한다. 서버 호출 실패는 로그아웃을 막지 않는다. */
export async function endSession(): Promise<void> {
  const refreshToken = session?.tokens.refreshToken;
  session = null;
  await storage.remove();
  if (refreshToken) {
    await postRefreshToken('logout', refreshToken).catch(() => undefined);
  }
}

/** - refresh token이 거절되어 다시 로그인해야 할 때 호출할 함수를 등록한다. */
export function onSessionExpired(listener: () => void): () => void {
  expiredListener = listener;
  return () => {
    expiredListener = null;
  };
}

/**
 * - 인증이 필요한 API 호출에 사용한다.
 * - 401이면 토큰을 재발급해 한 번만 다시 보낸다.
 */
export async function authFetch(url: string, init: RequestInit = {}): Promise<Response> {
  const send = () =>
    fetch(url, {
      ...init,
      headers: {
        ...(init.headers as Record<string, string>),
        ...(session ? { Authorization: `Bearer ${session.tokens.accessToken}` } : {}),
      },
    });

  const usedToken = session?.tokens.accessToken;
  const response = await send();
  if (response.status !== 401 || !session) return response;

  // 그 사이 다른 요청이 이미 재발급했다면 새 토큰으로 바로 다시 보낸다.
  if (session.tokens.accessToken === usedToken) {
    // refresh token은 1회용이라 동시에 실패한 요청들은 재발급 하나를 함께 기다린다.
    refreshing ??= refresh().finally(() => {
      refreshing = null;
    });
    await refreshing;
  }

  return session && session.tokens.accessToken !== usedToken ? send() : response;
}

async function refresh(): Promise<void> {
  if (!session) return;
  const { tokens, provider } = session;
  const response = await postRefreshToken('refresh', tokens.refreshToken);

  // 재발급 중에 로그아웃했거나 다시 로그인했다면 결과를 버린다.
  if (session?.tokens.refreshToken !== tokens.refreshToken) return;

  if (response.status === 401) {
    session = null;
    await storage.remove();
    expiredListener?.();
    return;
  }

  // 서버 장애는 로그아웃 사유가 아니므로 세션을 유지한다.
  if (!response.ok) return;

  const body = (await response.json()) as ApiResponse<TokenResponse>;
  if (body.data) await saveSession({ tokens: body.data, provider });
}

function postRefreshToken(action: 'refresh' | 'logout', refreshToken: string): Promise<Response> {
  return fetch(`${authConfig.apiBaseUrl}/api/v1/auth/${action}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  });
}
