package com.leejun.recipeapp.domain.moderation.controller

import com.leejun.recipeapp.domain.moderation.dto.BlockedUserResponse
import com.leejun.recipeapp.domain.moderation.dto.ReportRecipeRequest
import com.leejun.recipeapp.domain.moderation.service.ModerationService
import com.leejun.recipeapp.global.response.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

/**
 * - 신고와 차단 API다. 모두 로그인이 필요하다.
 */
@RestController
@RequestMapping("/api/v1")
class ModerationController(
    private val moderationService: ModerationService
) {

    @PostMapping("/recipes/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    fun report(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: ReportRecipeRequest
    ): ApiResponse<String> {
        moderationService.reportRecipe(authentication.principal as Long, id, request.reason!!)
        return ApiResponse.ok("reported")
    }

    @PostMapping("/users/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun block(authentication: Authentication, @PathVariable id: Long) {
        moderationService.blockUser(authentication.principal as Long, id)
    }

    @DeleteMapping("/users/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun unblock(authentication: Authentication, @PathVariable id: Long) {
        moderationService.unblockUser(authentication.principal as Long, id)
    }

    @GetMapping("/users/me/blocks")
    fun blockedUsers(authentication: Authentication): ApiResponse<List<BlockedUserResponse>> =
        ApiResponse.ok(moderationService.getBlockedUsers(authentication.principal as Long))
}
