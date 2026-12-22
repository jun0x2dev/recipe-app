package com.leejun.recipeapp.domain.comment.dto

import com.leejun.recipeapp.domain.comment.entity.CommentReport
import com.leejun.recipeapp.domain.comment.entity.CommentType
import com.leejun.recipeapp.domain.comment.entity.RecipeComment
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.springframework.data.domain.Page
import java.time.Duration
import java.time.LocalDateTime

data class CommentRequest(
    @field:NotNull(message = "종류를 선택해주세요.")
    val type: CommentType?,
    @field:Min(1, message = "별점은 1~5점입니다.") @field:Max(5, message = "별점은 1~5점입니다.")
    val rating: Int? = null,
    @field:NotBlank(message = "내용을 입력해주세요.")
    @field:Size(max = 500, message = "500자까지 쓸 수 있습니다.")
    val content: String
)

data class CommentResponse(
    val id: Long,
    val userId: Long,
    val nickname: String,
    val type: CommentType,
    val rating: Int?,
    val content: String,
    val mine: Boolean,
    val byAuthor: Boolean,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(comment: RecipeComment, viewerId: Long) = CommentResponse(
            comment.id, comment.user.id, comment.user.nickname, comment.type, comment.rating, comment.content,
            comment.user.id == viewerId, comment.user.id == comment.recipe.user.id, comment.createdAt
        )
    }
}

data class CommentListResponse(
    val averageRating: Double?,
    val reviewCount: Long,
    val myReview: CommentResponse?,
    val comments: Page<CommentResponse>
)

data class CommentReportResponse(
    val id: Long,
    val commentId: Long,
    val recipeId: Long,
    val recipeTitle: String,
    val authorId: Long,
    val authorNickname: String,
    val content: String,
    val reason: ReportReason,
    val elapsedHours: Long
) {
    companion object {
        fun from(report: CommentReport) = CommentReportResponse(
            report.id, report.comment.id, report.comment.recipe.id, report.comment.recipe.title,
            report.comment.user.id, report.comment.user.nickname, report.comment.content, report.reason,
            Duration.between(report.createdAt, LocalDateTime.now()).toHours()
        )
    }
}
