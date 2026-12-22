package com.leejun.recipeapp.domain.admin.service.impl

import com.leejun.recipeapp.domain.admin.dto.StatsResponse
import com.leejun.recipeapp.domain.admin.dto.SuspendedUserResponse
import com.leejun.recipeapp.domain.admin.service.AdminService
import com.leejun.recipeapp.domain.auth.entity.UserRole
import com.leejun.recipeapp.domain.auth.entity.UserStatus
import com.leejun.recipeapp.domain.auth.repository.RefreshTokenRepository
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.comment.repository.CommentReportRepository
import com.leejun.recipeapp.domain.moderation.repository.RecipeReportRepository
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class AdminServiceImpl(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val recipeRepository: RecipeRepository,
    private val reportRepository: RecipeReportRepository,
    private val commentReportRepository: CommentReportRepository
) : AdminService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getStats(days: Int): StatsResponse {
        val now = LocalDateTime.now()
        val period = now.minusDays(days.coerceIn(1, 365).toLong())
        return StatsResponse(
            activeNow = userRepository.countByLastActiveAtAfter(now.minusMinutes(5)),
            activeToday = userRepository.countByLastActiveAtAfter(now.minusHours(24)),
            activeInPeriod = userRepository.countByLastActiveAtAfter(period),
            activeInMonth = userRepository.countByLastActiveAtAfter(now.minusDays(30)),
            activeEver = userRepository.countByLastActiveAtIsNotNull(),
            members = userRepository.countByDeletedAtIsNull(),
            newInPeriod = userRepository.countByDeletedAtIsNullAndCreatedAtAfter(period),
            recipes = recipeRepository.countByDeletedAtIsNull(),
            pendingReports = reportRepository.findPending(PageRequest.of(0, 1)).totalElements +
                commentReportRepository.findPending(PageRequest.of(0, 1)).totalElements
        )
    }

    @Transactional
    override fun suspend(userId: Long) {
        val user = findUser(userId)
        // 관리자끼리, 또는 자기 자신을 정지해 아무도 관리할 수 없게 되는 것을 막는다.
        if (user.role == UserRole.ADMIN) throw CustomException(ErrorCode.CANNOT_SUSPEND_ADMIN)
        user.suspend()
        refreshTokenRepository.deleteAllByUserId(userId)
        log.info("User suspended: {}", userId)
    }

    @Transactional
    override fun unsuspend(userId: Long) {
        findUser(userId).unsuspend()
        log.info("User unsuspended: {}", userId)
    }

    override fun getSuspendedUsers(): List<SuspendedUserResponse> =
        userRepository.findAllByStatus(UserStatus.SUSPENDED).map { SuspendedUserResponse(it.id, it.nickname) }

    private fun findUser(userId: Long) =
        userRepository.findByIdAndDeletedAtIsNull(userId) ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
}
