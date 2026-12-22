package com.leejun.recipeapp.domain.recipe.service.impl

import com.leejun.recipeapp.domain.recipe.dto.SharePreview
import com.leejun.recipeapp.domain.auth.entity.UserRole
import com.leejun.recipeapp.domain.auth.entity.UserStatus
import com.leejun.recipeapp.domain.group.repository.GroupRecipeRepository
import com.leejun.recipeapp.domain.moderation.repository.RecipeReportRepository
import com.leejun.recipeapp.domain.comment.repository.RecipeCommentRepository
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.moderation.repository.UserBlockRepository
import com.leejun.recipeapp.domain.recipe.dto.*
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeLike
import com.leejun.recipeapp.domain.recipe.repository.RecipeCategoryRepository
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeLikeRepository
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.domain.recipe.service.RecipeCategoryClassifier
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * - 레시피 도메인 서비스 구현체다.
 * - 생성, 조회, 수정, 삭제 정책을 구현한다.
 * - 소유자 검증이 필요한 작업은 공통 헬퍼로 처리한다.
 */
@Service
class RecipeServiceImpl(
    private val recipeRepository: RecipeRepository,
    private val recipeLikeRepository: RecipeLikeRepository,
    private val userRepository: UserRepository,
    private val categoryClassifier: RecipeCategoryClassifier,
    private val userBlockRepository: UserBlockRepository,
    private val categoryRepository: RecipeCategoryRepository,
    private val commentRepository: RecipeCommentRepository,
    private val groupRecipeRepository: GroupRecipeRepository,
    private val reportRepository: RecipeReportRepository
) : RecipeService {

    override fun findAccessible(userId: Long, recipeId: Long): Recipe {
        val recipe = findUnblockedRecipeOrThrow(userId, recipeId)
        val open = recipe.user.id == userId || recipe.visibility == RecipeVisibility.PUBLIC
        if (!open && groupRecipeRepository.countSharedWith(userId, recipeId) == 0L && !isReportReviewer(userId, recipeId)) {
            throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)
        }
        return recipe
    }

    /** - 그룹에서 신고된 비공개 레시피는 관리자가 내용을 확인할 수 있어야 한다. */
    private fun isReportReviewer(userId: Long, recipeId: Long): Boolean =
        reportRepository.existsByRecipeId(recipeId) &&
            userRepository.findByIdAndDeletedAtIsNull(userId)?.role == UserRole.ADMIN

    override fun getSharePreview(recipeId: Long): SharePreview? =
        recipeRepository.findByIdAndDeletedAtIsNull(recipeId)
            ?.takeIf { it.visibility == RecipeVisibility.PUBLIC && it.user.status == UserStatus.ACTIVE }
            ?.let { SharePreview(it.title, it.description) }

    @Transactional(readOnly = true)
    override fun getCategories(): List<RecipeCategoryResponse> =
        categoryRepository.findAllByOrderBySortOrderAsc().map { RecipeCategoryResponse.from(it) }

    @Transactional
    override fun createRecipe(userId: Long, request: CreateRecipeRequest): RecipeResponse {
        val user = userRepository.findByIdAndDeletedAtIsNull(userId)
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)

        val recipe = Recipe.create(
            user = user,
            title = request.title.trim(),
            description = request.description?.trim()?.ifBlank { null },
            servings = request.servings,
            cookingTimeMinutes = request.cookingTimeMinutes,
            visibility = request.visibility
        )

        // 제목 키워드 매칭으로 카테고리를 자동 분류한다.
        recipe.category = categoryClassifier.classify(request.title.trim())

        request.ingredients
            .mapIndexed { index, ingredient -> index + 1 to ingredient }
            .forEach { (sortOrder, ingredient) ->
                recipe.addIngredient(
                    name = ingredient.name.trim(),
                    amount = ingredient.amount?.trim()?.ifBlank { null },
                    sortOrder = sortOrder
                )
            }

        request.steps
            .mapIndexed { index, step -> index + 1 to step }
            .forEach { (sortOrder, step) ->
                recipe.addStep(
                    description = step.description.trim(),
                    sortOrder = sortOrder
                )
            }

        return RecipeResponse.from(recipeRepository.save(recipe), liked = false)
    }

    @Transactional
    override fun getRecipe(userId: Long, recipeId: Long): RecipeResponse {
        val recipe = findAccessible(userId, recipeId)

        // 본인 레시피가 아닐 때만 조회수를 증가시킨다.
        if (recipe.user.id != userId) {
            recipe.incrementViewCount()
        }

        val liked = recipeLikeRepository.existsByUserIdAndRecipeId(userId, recipeId)
        return RecipeResponse.from(recipe, liked)
    }

    @Transactional(readOnly = true)
    override fun getMyRecipes(userId: Long, keyword: String?, pageable: Pageable): Page<RecipeListResponse> {
        val likeKeyword = keyword?.takeIf { it.isNotBlank() }?.let { "%${it.lowercase()}%" }
        return toListResponses(userId, recipeRepository.findMyRecipes(userId, likeKeyword, pageable))
    }

    @Transactional(readOnly = true)
    override fun getPublicRecipes(userId: Long, keyword: String?, pageable: Pageable): Page<RecipeListResponse> {
        val likeKeyword = keyword?.takeIf { it.isNotBlank() }?.let { "%${it.lowercase()}%" }
        val recipes = recipeRepository.findByVisibility(userId, RecipeVisibility.PUBLIC, likeKeyword, pageable)
        return toListResponses(userId, recipes)
    }

    @Transactional
    override fun updateRecipe(userId: Long, recipeId: Long, request: UpdateRecipeRequest): RecipeResponse {
        val recipe = findOwnedRecipeOrThrow(recipeId, userId)

        recipe.update(
            title = request.title.trim(),
            description = request.description?.trim()?.ifBlank { null },
            servings = request.servings,
            cookingTimeMinutes = request.cookingTimeMinutes,
            visibility = request.visibility
        )

        // 제목이 변경되었으면 카테고리를 재분류한다.
        recipe.category = categoryClassifier.classify(request.title.trim())

        recipe.replaceIngredients(
            request.ingredients.map { it.name.trim() to it.amount?.trim()?.ifBlank { null } }
        )

        recipe.replaceSteps(
            request.steps.map { it.description.trim() }
        )

        val liked = recipeLikeRepository.existsByUserIdAndRecipeId(userId, recipeId)
        return RecipeResponse.from(recipeRepository.save(recipe), liked)
    }

    @Transactional
    override fun deleteRecipe(userId: Long, recipeId: Long) {
        val recipe = findOwnedRecipeOrThrow(recipeId, userId)
        recipe.softDelete()
    }

    @Transactional
    override fun toggleLike(userId: Long, recipeId: Long): Boolean {
        val recipe = findAccessible(userId, recipeId)
        val user = userRepository.findByIdAndDeletedAtIsNull(userId)
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)

        val alreadyLiked = recipeLikeRepository.existsByUserIdAndRecipeId(userId, recipeId)

        if (alreadyLiked) {
            recipeLikeRepository.deleteByUserIdAndRecipeId(userId, recipeId)
            recipe.decrementLikeCount()
            return false
        } else {
            recipeLikeRepository.save(RecipeLike.create(user, recipe))
            recipe.incrementLikeCount()
            return true
        }
    }

    @Transactional(readOnly = true)
    override fun isLiked(userId: Long, recipeId: Long): Boolean {
        return recipeLikeRepository.existsByUserIdAndRecipeId(userId, recipeId)
    }

    @Transactional(readOnly = true)
    override fun getLikedRecipes(userId: Long, pageable: Pageable): Page<RecipeListResponse> {
        return toListResponses(userId, recipeRepository.findLikedRecipes(userId, pageable))
    }

    private fun findActiveRecipeOrThrow(recipeId: Long): Recipe {
        return recipeRepository.findByIdAndDeletedAtIsNull(recipeId)
            ?: throw CustomException(ErrorCode.RECIPE_NOT_FOUND)
    }

    /** - 좋아요 여부는 페이지 전체를 한 번에 조회한다. */
    private fun toListResponses(userId: Long, recipes: Page<Recipe>): Page<RecipeListResponse> {
        val likedIds = recipeLikeRepository.findLikedRecipeIds(userId, recipes.content.map { it.id }).toSet()
        val ratings = commentRepository.summarize(recipes.content.map { it.id }).associateBy { it.recipeId }
        return recipes.map { RecipeListResponse.from(it, it.id in likedIds, ratings[it.id]?.average, ratings[it.id]?.count ?: 0) }
    }

    /** - 차단한 사용자의 레시피는 없는 것으로 취급한다. */
    private fun findUnblockedRecipeOrThrow(userId: Long, recipeId: Long): Recipe {
        val recipe = findActiveRecipeOrThrow(recipeId)

        val hidden = recipe.user.id != userId && recipe.user.status != UserStatus.ACTIVE
        if (hidden || userBlockRepository.existsByBlockerIdAndBlockedId(userId, recipe.user.id)) {
            throw CustomException(ErrorCode.RECIPE_NOT_FOUND)
        }

        return recipe
    }

    private fun findOwnedRecipeOrThrow(recipeId: Long, userId: Long): Recipe {
        val recipe = findActiveRecipeOrThrow(recipeId)

        if (recipe.user.id != userId) {
            throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)
        }

        return recipe
    }
}
