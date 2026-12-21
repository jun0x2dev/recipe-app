package com.leejun.recipeapp.domain.moderation.dto

import com.leejun.recipeapp.domain.moderation.entity.RecipeReport
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import com.leejun.recipeapp.domain.moderation.entity.UserBlock
import jakarta.validation.constraints.NotNull
import java.time.LocalDateTime

data class ReportRecipeRequest(
    @field:NotNull(message = "신고 사유를 선택해주세요.")
    val reason: ReportReason?
)

data class BlockedUserResponse(
    val userId: Long,
    val nickname: String
) {
    companion object {
        fun from(block: UserBlock): BlockedUserResponse =
            BlockedUserResponse(block.blocked.id, block.blocked.nickname)
    }
}

data class ReportResponse(
    val id: Long,
    val recipeId: Long,
    val recipeTitle: String,
    val authorId: Long,
    val reporterId: Long,
    val reason: ReportReason,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(report: RecipeReport): ReportResponse =
            ReportResponse(
                id = report.id,
                recipeId = report.recipe.id,
                recipeTitle = report.recipe.title,
                authorId = report.recipe.user.id,
                reporterId = report.reporter.id,
                reason = report.reason,
                createdAt = report.createdAt
            )
    }
}
