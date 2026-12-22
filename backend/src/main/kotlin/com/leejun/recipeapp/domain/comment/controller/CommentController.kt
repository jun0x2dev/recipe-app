package com.leejun.recipeapp.domain.comment.controller

import com.leejun.recipeapp.domain.comment.dto.CommentListResponse
import com.leejun.recipeapp.domain.comment.dto.CommentRequest
import com.leejun.recipeapp.domain.comment.service.CommentService
import com.leejun.recipeapp.domain.moderation.dto.ReportRecipeRequest
import com.leejun.recipeapp.global.response.ApiResponse
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1")
class CommentController(private val commentService: CommentService) {

    @GetMapping("/recipes/{recipeId}/comments")
    fun list(
        authentication: Authentication,
        @PathVariable recipeId: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<CommentListResponse> = ApiResponse.ok(
        commentService.getComments(userId(authentication), recipeId, PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 50)))
    )

    @PostMapping("/recipes/{recipeId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(authentication: Authentication, @PathVariable recipeId: Long, @Valid @RequestBody request: CommentRequest) {
        commentService.create(userId(authentication), recipeId, request)
    }

    @PutMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun update(authentication: Authentication, @PathVariable id: Long, @Valid @RequestBody request: CommentRequest) {
        commentService.update(userId(authentication), id, request)
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(authentication: Authentication, @PathVariable id: Long) {
        commentService.delete(userId(authentication), id)
    }

    @PostMapping("/comments/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    fun report(authentication: Authentication, @PathVariable id: Long, @Valid @RequestBody request: ReportRecipeRequest) {
        commentService.report(userId(authentication), id, request.reason!!)
    }

    private fun userId(authentication: Authentication) = authentication.principal as Long
}
