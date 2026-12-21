package com.leejun.recipeapp.domain.moderation.controller

import com.leejun.recipeapp.domain.moderation.dto.ReportResponse
import com.leejun.recipeapp.domain.moderation.service.ModerationService
import com.leejun.recipeapp.global.response.ApiResponse
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

/**
 * - 신고 처리 API다. `/api/v1/admin/` 경로는 SecurityConfig에서 ADMIN 권한으로 제한된다.
 */
@RestController
@RequestMapping("/api/v1/admin")
class AdminModerationController(
    private val moderationService: ModerationService
) {

    @GetMapping("/reports")
    fun reports(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<Page<ReportResponse>> =
        ApiResponse.ok(moderationService.getPendingReports(PageRequest.of(page, size)))

    @DeleteMapping("/reports/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun dismiss(@PathVariable id: Long) {
        moderationService.dismissReport(id)
    }

    @DeleteMapping("/recipes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun takeDown(@PathVariable id: Long) {
        moderationService.takeDownRecipe(id)
    }
}
