package com.leejun.recipeapp.domain.moderation.service

import com.leejun.recipeapp.domain.moderation.dto.BlockedUserResponse
import com.leejun.recipeapp.domain.moderation.dto.ReportResponse
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

/**
 * - 신고, 차단, 신고 처리 기능을 정의한다.
 */
interface ModerationService {

    fun reportRecipe(userId: Long, recipeId: Long, reason: ReportReason)

    fun blockUser(userId: Long, targetId: Long)

    fun unblockUser(userId: Long, targetId: Long)

    fun getBlockedUsers(userId: Long): List<BlockedUserResponse>

    fun getPendingReports(pageable: Pageable): Page<ReportResponse>

    fun takeDownRecipe(recipeId: Long)

    /** - 문제가 없는 신고를 목록에서 지운다. */
    fun dismissReport(reportId: Long)
}
