package com.leejun.recipeapp.domain.recipe.repository

import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

/**
 * - 레시피 엔티티의 영속성 접근을 담당한다.
 * - 삭제되지 않은 레시피만 조회하도록 deletedAt IS NULL 조건을 공통 적용한다.
 */
interface RecipeRepository : JpaRepository<Recipe, Long> {

    /**
     * - 삭제되지 않은 단일 레시피를 조회한다.
     */
    fun findByIdAndDeletedAtIsNull(id: Long): Recipe?

    fun countByDeletedAtIsNull(): Long

    /**
     * - 논리 삭제된 것을 포함해 사용자의 모든 레시피를 조회한다. 탈퇴 처리에 사용한다.
     */
    fun findAllByUserId(userId: Long): List<Recipe>

    /**
     * - 사용자가 좋아요한 레시피의 좋아요 수를 하나씩 줄인다. 좋아요를 지우기 전에 호출한다.
     */
    @Modifying
    @Query(
        """
        UPDATE Recipe r SET r.likeCount = r.likeCount - 1
        WHERE r.likeCount > 0
          AND r.id IN (SELECT l.recipe.id FROM RecipeLike l WHERE l.user.id = :userId)
        """
    )
    fun decrementLikeCountOfRecipesLikedBy(userId: Long)

    /**
     * - 특정 사용자의 레시피를 최신순으로 페이징 조회한다.
     * - keyword가 null이면 전체 조회, 있으면 제목 부분 일치 검색한다.
     * - keyword는 서비스에서 '%keyword%' 형태로 전달한다.
     */
    @Query(
        """
        SELECT r FROM Recipe r
        WHERE r.user.id = :userId
          AND r.deletedAt IS NULL
          AND (:keyword IS NULL OR LOWER(r.title) LIKE :keyword)
        ORDER BY r.createdAt DESC
        """
    )
    fun findMyRecipes(userId: Long, keyword: String?, pageable: Pageable): Page<Recipe>

    /**
     * - 공개 레시피를 최신순으로 페이징 조회한다.
     * - 둘러보기 화면에서 사용한다.
     */
    @Query(
        """
        SELECT r FROM Recipe r
        WHERE r.visibility = :visibility
          AND r.deletedAt IS NULL
          AND r.user.status = com.leejun.recipeapp.domain.auth.entity.UserStatus.ACTIVE
          AND r.user.id NOT IN (SELECT b.blocked.id FROM UserBlock b WHERE b.blocker.id = :userId)
          AND (:keyword IS NULL OR LOWER(r.title) LIKE :keyword)
        ORDER BY r.createdAt DESC
        """
    )
    fun findByVisibility(userId: Long, visibility: RecipeVisibility, keyword: String?, pageable: Pageable): Page<Recipe>

    /**
     * - 특정 사용자가 좋아요한 레시피를 최신 좋아요 순으로 페이징 조회한다.
     * - 삭제된 레시피는 제외한다.
     */
    @Query(
        """
        SELECT r FROM Recipe r
        JOIN RecipeLike rl ON rl.recipe = r
        WHERE rl.user.id = :userId
          AND r.deletedAt IS NULL
          AND (r.visibility = com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility.PUBLIC OR r.user.id = :userId)
          AND r.user.status = com.leejun.recipeapp.domain.auth.entity.UserStatus.ACTIVE
          AND r.user.id NOT IN (SELECT b.blocked.id FROM UserBlock b WHERE b.blocker.id = :userId)
        ORDER BY rl.createdAt DESC
        """
    )
    fun findLikedRecipes(userId: Long, pageable: Pageable): Page<Recipe>

    /** - 사용자가 작성했거나 좋아요한 레시피의 카테고리 id다. 메뉴 추천에 쓴다. */
    @Query(
        """
        SELECT DISTINCT r.category.id FROM Recipe r
        WHERE r.deletedAt IS NULL
          AND (r.user.id = :userId OR r.id IN (SELECT l.recipe.id FROM RecipeLike l WHERE l.user.id = :userId))
        """
    )
    fun findPreferredCategoryIds(userId: Long): List<Long>

    /** - 사용자가 작성했거나 좋아요한 레시피의 제목이다. 메뉴 추천에 쓴다. */
    @Query(
        """
        SELECT r.title FROM Recipe r
        WHERE r.deletedAt IS NULL
          AND (r.user.id = :userId OR r.id IN (SELECT l.recipe.id FROM RecipeLike l WHERE l.user.id = :userId))
        """
    )
    fun findPreferredTitles(userId: Long): List<String>
}
