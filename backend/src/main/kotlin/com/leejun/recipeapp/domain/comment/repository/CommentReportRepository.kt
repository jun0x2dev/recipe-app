package com.leejun.recipeapp.domain.comment.repository

import com.leejun.recipeapp.domain.comment.entity.CommentReport
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface CommentReportRepository : JpaRepository<CommentReport, Long> {

    fun existsByReporterIdAndCommentId(reporterId: Long, commentId: Long): Boolean

    @Query(
        value = "SELECT p FROM CommentReport p JOIN FETCH p.comment c JOIN FETCH c.user JOIN FETCH c.recipe ORDER BY p.createdAt ASC",
        countQuery = "SELECT COUNT(p) FROM CommentReport p"
    )
    fun findPending(pageable: Pageable): Page<CommentReport>

    @Modifying
    @Query("DELETE FROM CommentReport p WHERE p.comment.id = :commentId")
    fun deleteAllByCommentId(commentId: Long)

    /** - 탈퇴하는 사용자가 접수한 신고와, 함께 지워질 글에 대한 신고를 지운다. */
    @Modifying
    @Query(
        """
        DELETE FROM CommentReport p
        WHERE p.reporter.id = :userId
           OR p.comment.id IN (SELECT c.id FROM RecipeComment c WHERE c.user.id = :userId
                OR c.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId))
        """
    )
    fun deleteAllRelatedToUser(userId: Long)
}
