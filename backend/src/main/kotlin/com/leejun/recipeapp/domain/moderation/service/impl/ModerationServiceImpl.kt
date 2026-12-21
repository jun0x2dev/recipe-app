package com.leejun.recipeapp.domain.moderation.service.impl

import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.moderation.dto.BlockedUserResponse
import com.leejun.recipeapp.domain.moderation.dto.ReportResponse
import com.leejun.recipeapp.domain.moderation.entity.RecipeReport
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import com.leejun.recipeapp.domain.moderation.entity.UserBlock
import com.leejun.recipeapp.domain.moderation.repository.RecipeReportRepository
import com.leejun.recipeapp.domain.moderation.repository.UserBlockRepository
import com.leejun.recipeapp.domain.moderation.service.ModerationService
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class ModerationServiceImpl(
    private val reportRepository: RecipeReportRepository,
    private val blockRepository: UserBlockRepository,
    private val recipeRepository: RecipeRepository,
    private val userRepository: UserRepository
) : ModerationService {

    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    override fun reportRecipe(userId: Long, recipeId: Long, reason: ReportReason) {
        val reporter = findUser(userId)
        val recipe = recipeRepository.findByIdAndDeletedAtIsNull(recipeId)
            ?: throw CustomException(ErrorCode.RECIPE_NOT_FOUND)

        if (recipe.user.id == userId) throw CustomException(ErrorCode.CANNOT_REPORT_OWN_RECIPE)
        if (recipe.visibility != RecipeVisibility.PUBLIC) throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)
        if (reportRepository.existsByReporterIdAndRecipeId(userId, recipeId)) {
            throw CustomException(ErrorCode.REPORT_ALREADY_EXISTS)
        }

        reportRepository.save(RecipeReport.create(reporter, recipe, reason))
        log.info("Recipe reported: recipeId={}, reason={}", recipeId, reason)
    }

    @Transactional
    override fun blockUser(userId: Long, targetId: Long) {
        if (userId == targetId) throw CustomException(ErrorCode.CANNOT_BLOCK_SELF)
        val blocker = findUser(userId)
        val target = findUser(targetId)

        // 이미 차단한 상태면 그대로 성공으로 처리한다.
        if (!blockRepository.existsByBlockerIdAndBlockedId(userId, targetId)) {
            blockRepository.save(UserBlock.create(blocker, target))
            log.info("User blocked: blockerId={}, blockedId={}", userId, targetId)
        }
    }

    @Transactional
    override fun unblockUser(userId: Long, targetId: Long) {
        blockRepository.deleteByBlockerIdAndBlockedId(userId, targetId)
    }

    override fun getBlockedUsers(userId: Long): List<BlockedUserResponse> =
        blockRepository.findAllByBlockerId(userId).map { BlockedUserResponse.from(it) }

    override fun getPendingReports(pageable: Pageable): Page<ReportResponse> =
        reportRepository.findPending(pageable).map { ReportResponse.from(it) }

    @Transactional
    override fun takeDownRecipe(recipeId: Long) {
        val recipe = recipeRepository.findByIdAndDeletedAtIsNull(recipeId)
            ?: throw CustomException(ErrorCode.RECIPE_NOT_FOUND)
        recipe.softDelete()
        log.info("Recipe taken down by admin: recipeId={}", recipeId)
    }

    @Transactional
    override fun dismissReport(reportId: Long) {
        reportRepository.deleteById(reportId)
        log.info("Report dismissed by admin: reportId={}", reportId)
    }

    private fun findUser(userId: Long) =
        userRepository.findByIdAndDeletedAtIsNull(userId)
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
}
