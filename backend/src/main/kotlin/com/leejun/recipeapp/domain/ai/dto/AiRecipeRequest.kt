package com.leejun.recipeapp.domain.ai.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/**
 * - 음식명 기반 AI 레시피 생성 요청 DTO다.
 * - 클라이언트가 `/api/v1/ai/recipes/generate`에 보내는 본문이다.
 */
data class AiGenerateRequest(
    @field:NotBlank(message = "음식명을 입력해주세요.")
    val query: String
)

/**
 * - 유튜브 쇼츠 기반 AI 레시피 추출 요청 DTO다.
 * - 클라이언트가 `/api/v1/ai/recipes/extract`에 보내는 본문이다.
 */
data class AiExtractRequest(
    @field:NotBlank(message = "유튜브 링크를 입력해주세요.")
    val url: String
)

/**
 * - 캡처 이미지 요청이다. image는 base64 문자열이며 약 6MB까지 받는다.
 */
data class AiImageRequest(
    @field:NotBlank(message = "이미지를 선택해주세요.")
    @field:Size(max = 8_000_000, message = "이미지가 너무 큽니다.")
    val image: String
)
