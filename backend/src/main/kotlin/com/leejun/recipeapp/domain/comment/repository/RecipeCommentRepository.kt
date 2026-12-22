package com.leejun.recipeapp.domain.comment.repository

import com.leejun.recipeapp.domain.comment.entity.CommentType
import com.leejun.recipeapp.domain.comment.entity.RecipeComment
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface RatingSummary {
    val recipeId: Long
    val average: Double
    val count: Long
}

private const val VISIBLE = """
    c.user.status = com.leejun.recipeapp.domain.auth.entity.UserStatus.ACTIVE
    AND c.user.id NOT IN (SELECT b.blocked.id FROM UserBlock b WHERE b.blocker.id = :userId)
"""

interface RecipeCommentRepository : JpaRepository<RecipeComment, Long> {

    @Query(
        value = "SELECT c FROM RecipeComment c JOIN FETCH c.user WHERE c.recipe.id = :recipeId AND " + VISIBLE + " ORDER BY c.createdAt DESC, c.id DESC",
        countQuery = "SELECT COUNT(c) FROM RecipeComment c WHERE c.recipe.id = :recipeId AND " + VISIBLE
    )
    fun findVisible(userId: Long, recipeId: Long, pageable: Pageable): Page<RecipeComment>

    /** - 평균 별점은 저장해 두지 않고 페이지의 레시피를 한 번에 센다. 탈퇴·정지·삭제가 바로 반영된다. */
    @Query(
        """
        SELECT c.recipe.id AS recipeId, AVG(c.rating) AS average, COUNT(c) AS count FROM RecipeComment c
        WHERE c.recipe.id IN :recipeIds AND c.type = com.leejun.recipeapp.domain.comment.entity.CommentType.REVIEW
          AND c.user.status = com.leejun.recipeapp.domain.auth.entity.UserStatus.ACTIVE
        GROUP BY c.recipe.id
        """
    )
    fun summarize(recipeIds: List<Long>): List<RatingSummary>

    fun findByRecipeIdAndUserIdAndType(recipeId: Long, userId: Long, type: CommentType): RecipeComment?

    @Modifying
    @Query("DELETE FROM RecipeComment c WHERE c.user.id = :userId OR c.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId)")
    fun deleteAllRelatedToUser(userId: Long)
}
