package com.leejun.recipeapp.domain.comment.service

import com.leejun.recipeapp.domain.comment.dto.CommentListResponse
import com.leejun.recipeapp.domain.comment.dto.CommentReportResponse
import com.leejun.recipeapp.domain.comment.dto.CommentRequest
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface CommentService {

    fun getComments(userId: Long, recipeId: Long, pageable: Pageable): CommentListResponse

    fun create(userId: Long, recipeId: Long, request: CommentRequest)

    /** - 자기 글의 내용과 별점을 고친다. 종류는 바꾸지 않는다. */
    fun update(userId: Long, commentId: Long, request: CommentRequest)

    fun delete(userId: Long, commentId: Long)

    fun report(userId: Long, commentId: Long, reason: ReportReason)

    fun getPendingReports(pageable: Pageable): Page<CommentReportResponse>

    fun dismissReport(reportId: Long)

    /** - 관리자가 신고된 글을 지운다. */
    fun takeDown(commentId: Long)

    /** - 탈퇴하는 사용자와 관련된 글과 신고를 모두 지운다. */
    fun purgeUser(userId: Long)
}
