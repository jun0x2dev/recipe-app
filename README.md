# Recipe App

나만의 레시피를 기록하고 공유하는 iOS 앱입니다.
요리 이름을 적거나 레시피 캡처를 올리면 AI가 초안을 써 주고, 공개한 레시피는 다른 사람과 나눌 수 있습니다.

> **현재 상태:** 사이드 프로젝트로 개발 중이며 iOS 앱스토어 출시를 목표로 합니다. 레시피 작성·조회·좋아요·요리모드와 AI 자동 작성은 동작합니다. Apple 로그인, 음성 명령은 아직 없습니다.

## 시연

<table>
<tr>
<td width="380"><img src="./assets/demo.gif" width="360" alt="AI로 레시피를 작성해 저장하고, 공개 레시피에 좋아요를 누른 뒤 요리모드를 시작하는 모바일 화면"></td>
<td valign="top">

1. **내 레시피**: 공개·비공개 레시피를 한곳에서 봅니다. 카테고리는 제목으로 자동 분류합니다.
2. **기록하기**: 유튜브 링크, 요리 이름, 직접 작성 중에서 고릅니다.
3. **AI 자동 작성**: `제육볶음`만 입력하면 로컬 LLM이 재료와 조리 순서를 씁니다.
4. **검토 후 저장**: 초안을 확인하고 공개 여부를 정해 저장합니다.
5. **둘러보기**: 다른 사람의 공개 레시피를 보고 좋아요를 누릅니다.
6. **요리모드**: 재료 확인부터 한 단계씩 진행합니다.

</td>
</tr>
</table>

실제 백엔드, PostgreSQL, AI Worker, Ollama(gemma3:4b)에 연결해 **웹 빌드를 모바일 크기로** 녹화했습니다. iOS 기기 화면과는 다를 수 있습니다. 녹화에서는 소셜 로그인 대신 테스트 계정을 썼고, AI 작성 대기 시간은 줄였습니다. AI 초안은 어색한 재료가 섞일 수 있어 저장 전에 검토해야 합니다.

## 화면

| 화면 | 내용 |
|---|---|
| 로그인 | Google, Naver 소셜 로그인 (Apple은 준비 중) |
| 홈 | 내 레시피 목록, 검색, 공유 중 필터 |
| 작성 | 요리 이름·캡처 이미지로 AI 초안, 유튜브 링크에서 가져오기, 직접 작성 |
| 상세·요리모드 | 재료와 조리 순서, 좋아요, 단계별 진행 |
| 둘러보기 | 공개 레시피 목록, 좋아요 |
| 오메추 | 메뉴 추천, 해먹기(레시피 연결)·배달앱 열기(메뉴 이름 복사) |
| 공유 | 제목·재료·조리 순서 글 또는 이미지 카드로 공유, 공개 레시피는 링크로 앱 열기(도메인 설정 후) |
| 후기·질문 | 공개 레시피의 별점 후기, 댓글, 질문, 신고 |
| 그룹 | 초대 코드로 모여 레시피를 함께 보기(비공개 레시피 포함) |
| 관리자 | 접속 통계, 신고 처리, 이용 정지, 추천 메뉴 추가 |

## 아키텍처

```mermaid
flowchart LR
    App[모바일 앱<br/>Expo] -->|REST + JWT| API[backend<br/>Spring Boot :8089]
    API --> DB[(PostgreSQL)]
    API -->|AI 요청 프록시| Worker[ai-worker<br/>FastAPI :8001]
    Worker --> LLM[Ollama<br/>gemma3:4b]
    Worker -->|메타데이터| YT[YouTube]
```

- 앱은 AI Worker를 직접 호출하지 않습니다. 인증을 백엔드 한 곳에서 처리합니다.
- LLM은 호스트의 Ollama를 씁니다. 외부 AI API 키가 필요 없습니다.
- 유튜브 추출은 현재 **영상 메타데이터만** 사용합니다. 음성 인식(STT)은 CPU 처리 속도 때문에 꺼 두었습니다.

## 로컬 실행

Docker, Node.js, [Ollama](https://ollama.com)가 필요합니다. iOS 앱 빌드에는 macOS와 Xcode가 필요합니다.

```bash
ollama pull gemma3:4b

cd infra
cp .env.example .env        # DB 계정과 JWT_SECRET을 채운다. 이메일 가입은 SIGNUP_ENABLED=true일 때만 열린다
docker compose up -d --build
```

```bash
cd apps/mobile
cp .env.example .env        # 소셜 로그인 클라이언트 ID를 채운다
npm ci
npx expo run:ios            # 네이티브 모듈을 쓰므로 Expo Go로는 실행하지 않는다
```

백엔드 테스트는 JDK 17에서 `cd backend && ./gradlew test`로 실행합니다.

## 기술 스택

| 구분 | 기술 |
|---|---|
| Mobile | React Native 0.81, Expo 54, TypeScript |
| Backend | Kotlin, Spring Boot 3.4, Spring Security, Spring Data JPA |
| Database | PostgreSQL 16, Flyway |
| AI | Python, FastAPI, Ollama |
| Infra | Docker Compose |

## 저장소 구조

```
apps/mobile/   Expo 앱
backend/       API 서버 (Spring Boot)
ai-worker/     레시피 생성·추출 (FastAPI)
infra/         Docker Compose
assets/        README 이미지
```
