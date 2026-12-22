package com.leejun.recipeapp.domain.comment.controller

import com.leejun.recipeapp.domain.comment.dto.CommentReportResponse
import com.leejun.recipeapp.domain.comment.service.CommentService
import com.leejun.recipeapp.global.response.ApiResponse
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/admin")
class AdminCommentController(private val commentService: CommentService) {

    @GetMapping("/comment-reports")
    fun reports(): ApiResponse<Page<CommentReportResponse>> =
        ApiResponse.ok(commentService.getPendingReports(PageRequest.of(0, 50)))

    @DeleteMapping("/comment-reports/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun dismiss(@PathVariable id: Long) {
        commentService.dismissReport(id)
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun takeDown(@PathVariable id: Long) {
        commentService.takeDown(id)
    }
}
