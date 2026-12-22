package com.leejun.recipeapp.domain.auth.service.impl

import com.leejun.recipeapp.domain.auth.dto.MeResponse
import com.leejun.recipeapp.domain.auth.repository.RefreshTokenRepository
import com.leejun.recipeapp.domain.auth.repository.UserAuthProviderRepository
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.auth.service.UserService
import com.leejun.recipeapp.domain.comment.service.CommentService
import com.leejun.recipeapp.domain.group.service.GroupService
import com.leejun.recipeapp.domain.menu.repository.MenuEventRepository
import com.leejun.recipeapp.domain.moderation.repository.RecipeReportRepository
import com.leejun.recipeapp.domain.moderation.repository.UserBlockRepository
import com.leejun.recipeapp.domain.recipe.repository.RecipeLikeRepository
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class UserServiceImpl(
    private val userRepository: UserRepository,
    private val userAuthProviderRepository: UserAuthProviderRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val recipeRepository: RecipeRepository,
    private val recipeLikeRepository: RecipeLikeRepository,
    private val recipeReportRepository: RecipeReportRepository,
    private val userBlockRepository: UserBlockRepository,
    private val menuEventRepository: MenuEventRepository,
    private val commentService: CommentService,
    private val groupService: GroupService
) : UserService {

    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    override fun touch(userId: Long) = userRepository.touch(userId, LocalDateTime.now())

    override fun getMe(userId: Long): MeResponse =
        userRepository.findByIdAndDeletedAtIsNull(userId)?.let { MeResponse.from(it) }
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)

    /**
     * - 계정과 사용자가 만든 데이터를 지운다.
     * - 소셜 연결도 지우므로 같은 소셜 계정으로 다시 로그인하면 새 사용자가 된다.
     */
    @Transactional
    override fun withdraw(userId: Long) {
        val user = userRepository.findByIdAndDeletedAtIsNull(userId)
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)

        recipeRepository.decrementLikeCountOfRecipesLikedBy(userId)
        recipeLikeRepository.deleteAllRelatedToUser(userId)
        recipeReportRepository.deleteAllRelatedToUser(userId)
        userBlockRepository.deleteAllRelatedToUser(userId)
        menuEventRepository.deleteAllByUserId(userId)
        commentService.purgeUser(userId)
        groupService.purgeUser(userId)
        // 재료와 조리 단계는 연관관계 cascade로 함께 지워진다.
        recipeRepository.deleteAll(recipeRepository.findAllByUserId(userId))
        userAuthProviderRepository.deleteAllByUserId(userId)
        refreshTokenRepository.deleteAllByUserId(userId)
        user.withdraw(LocalDateTime.now())

        log.info("User withdrawn: {}", userId)
    }
}
