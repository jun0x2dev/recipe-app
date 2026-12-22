package com.leejun.recipeapp.global.exception

import org.springframework.http.HttpStatus

/**
 * - API 실패 상황을 표준화한 에러 코드 목록이다.
 * - 각 코드는 HTTP 상태와 클라이언트 노출 메시지를 함께 가진다.
 * - 새로운 정책 오류가 생기면 이 enum에 먼저 추가한 뒤 예외 처리에서 사용한다.
 */
enum class ErrorCode(
    val status: HttpStatus,
    val message: String
) {
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "만료된 토큰입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다."),
    INVALID_OAUTH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 소셜 로그인 토큰입니다."),
    USER_NOT_ACTIVE(HttpStatus.FORBIDDEN, "사용할 수 없는 계정입니다."),
    CANNOT_SUSPEND_ADMIN(HttpStatus.BAD_REQUEST, "관리자는 정지할 수 없습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    OAUTH_PROVIDER_ERROR(HttpStatus.BAD_GATEWAY, "소셜 로그인 제공자 응답 처리 중 오류가 발생했습니다."),

    RECIPE_NOT_FOUND(HttpStatus.NOT_FOUND, "레시피를 찾을 수 없습니다."),
    RECIPE_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 레시피에 대한 권한이 없습니다."),
    RECIPE_LIKE_FAILED(HttpStatus.BAD_REQUEST, "좋아요 처리에 실패했습니다. 대상 레시피가 존재하지 않거나 삭제되었습니다."),

    REPORT_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 신고한 레시피입니다."),
    CANNOT_REPORT_OWN_RECIPE(HttpStatus.BAD_REQUEST, "내 레시피는 신고할 수 없습니다."),
    CANNOT_BLOCK_SELF(HttpStatus.BAD_REQUEST, "자기 자신은 차단할 수 없습니다."),

    SIGNUP_DISABLED(HttpStatus.FORBIDDEN, "이메일 회원가입은 제공하지 않습니다."),
    AI_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "AI 요청이 너무 많습니다. 잠시 후 다시 시도해주세요."),
    AI_RECIPE_NOT_FOUND(HttpStatus.UNPROCESSABLE_ENTITY, "레시피 내용을 찾지 못했습니다."),
    GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "그룹을 찾을 수 없습니다."),
    GROUP_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "그룹은 20개까지, 한 그룹은 30명까지입니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "글을 찾을 수 없습니다."),
    REVIEW_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 후기를 남겼습니다."),
    RATING_REQUIRED(HttpStatus.BAD_REQUEST, "별점을 선택해주세요."),
    CANNOT_REVIEW_OWN_RECIPE(HttpStatus.BAD_REQUEST, "내 레시피에는 후기를 남길 수 없습니다."),
    CANNOT_REPORT_OWN_COMMENT(HttpStatus.BAD_REQUEST, "내 글은 신고할 수 없습니다."),
    MENU_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 있는 메뉴입니다."),
    MENU_NOT_FOUND(HttpStatus.NOT_FOUND, "추천할 메뉴가 없습니다."),

    AI_WORKER_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "AI 서버에 연결할 수 없습니다. 잠시 후 다시 시도해주세요."),
    AI_WORKER_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "AI 처리 시간이 초과되었습니다. 잠시 후 다시 시도해주세요."),
    AI_WORKER_ERROR(HttpStatus.BAD_GATEWAY, "AI 레시피 생성 중 오류가 발생했습니다."),

    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.")
}
