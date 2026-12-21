package com.leejun.recipeapp.domain.recipe.repository

import com.leejun.recipeapp.domain.recipe.entity.RecipeLike
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

/**
 * - RecipeLike 엔티티의 저장소다.
 * - 좋아요 토글(존재 여부 확인 → 생성/삭제)에 필요한 쿼리를 제공한다.
 */
interface RecipeLikeRepository : JpaRepository<RecipeLike, Long> {

    /**
     * - 특정 사용자가 특정 레시피에 좋아요를 눌렀는지 확인한다.
     */
    fun existsByUserIdAndRecipeId(userId: Long, recipeId: Long): Boolean

    /**
     * - 주어진 레시피 중 사용자가 좋아요한 것의 id를 한 번에 조회한다. 목록 조회에 쓴다.
     */
    @Query("SELECT l.recipe.id FROM RecipeLike l WHERE l.user.id = :userId AND l.recipe.id IN :recipeIds")
    fun findLikedRecipeIds(userId: Long, recipeIds: Collection<Long>): List<Long>

    /**
     * - 특정 사용자의 특정 레시피 좋아요를 삭제한다.
     * - 토글 해제 시 사용한다.
     */
    fun deleteByUserIdAndRecipeId(userId: Long, recipeId: Long)

    /**
     * - 탈퇴하는 사용자가 누른 좋아요와, 그 사용자의 레시피에 달린 좋아요를 모두 지운다.
     */
    @Modifying
    @Query(
        """
        DELETE FROM RecipeLike l
        WHERE l.user.id = :userId
           OR l.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId)
        """
    )
    fun deleteAllRelatedToUser(userId: Long)
}
