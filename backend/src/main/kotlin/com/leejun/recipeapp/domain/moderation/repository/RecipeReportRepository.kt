package com.leejun.recipeapp.domain.moderation.repository

import com.leejun.recipeapp.domain.moderation.entity.RecipeReport
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface RecipeReportRepository : JpaRepository<RecipeReport, Long> {

    fun existsByRecipeId(recipeId: Long): Boolean

    fun existsByReporterIdAndRecipeId(reporterId: Long, recipeId: Long): Boolean

    /**
     * - 아직 내려가지 않은 레시피의 신고를 오래된 순으로 조회한다.
     */
    @Query(
        value = """
            SELECT p FROM RecipeReport p JOIN FETCH p.recipe r JOIN FETCH r.user
            WHERE r.deletedAt IS NULL
            ORDER BY p.createdAt ASC
        """,
        countQuery = "SELECT COUNT(p) FROM RecipeReport p WHERE p.recipe.deletedAt IS NULL"
    )
    fun findPending(pageable: Pageable): Page<RecipeReport>

    /**
     * - 탈퇴하는 사용자가 접수한 신고와, 그 사용자의 레시피에 대한 신고를 지운다.
     */
    @Modifying
    @Query(
        """
        DELETE FROM RecipeReport p
        WHERE p.reporter.id = :userId
           OR p.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId)
        """
    )
    fun deleteAllRelatedToUser(userId: Long)
}
