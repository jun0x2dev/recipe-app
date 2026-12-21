package com.leejun.recipeapp.domain.moderation.entity

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * - 사용자가 접수한 레시피 신고다.
 */
@Entity
@Table(
    name = "recipe_reports",
    uniqueConstraints = [UniqueConstraint(columnNames = ["reporter_id", "recipe_id"])]
)
class RecipeReport private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    val reporter: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    val recipe: Recipe,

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
        fun create(reporter: User, recipe: Recipe, reason: ReportReason): RecipeReport =
            RecipeReport(reporter, recipe, reason)
    }
}

enum class ReportReason {
    SPAM, INAPPROPRIATE, COPYRIGHT, OTHER
}
