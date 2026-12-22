package com.leejun.recipeapp.domain.comment.entity

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * - 후기·댓글·질문 신고다. 처리(삭제 또는 문제없음)하면 지운다.
 */
@Entity
@Table(name = "comment_reports", uniqueConstraints = [UniqueConstraint(columnNames = ["reporter_id", "comment_id"])])
class CommentReport private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    val reporter: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", nullable = false)
    val comment: RecipeComment,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    val reason: ReportReason
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()

    companion object {
        fun create(reporter: User, comment: RecipeComment, reason: ReportReason) = CommentReport(reporter, comment, reason)
    }
}
