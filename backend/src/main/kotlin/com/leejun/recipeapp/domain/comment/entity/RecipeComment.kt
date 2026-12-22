package com.leejun.recipeapp.domain.comment.entity

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import jakarta.persistence.*
import java.time.LocalDateTime

enum class CommentType { REVIEW, COMMENT, QUESTION }

/**
 * - 공개 레시피에 남기는 후기, 댓글, 질문이다. 별점은 후기에만 있다.
 */
@Entity
@Table(name = "recipe_comments")
class RecipeComment private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    val recipe: Recipe,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    val type: CommentType,

    rating: Int?,
    content: String
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column
    var rating: Int? = rating
        private set

    @Column(nullable = false, length = 500)
    var content: String = content
        private set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()

    fun edit(rating: Int?, content: String) {
        this.rating = rating
        this.content = content
    }

    companion object {
        fun create(recipe: Recipe, user: User, type: CommentType, rating: Int?, content: String) =
            RecipeComment(recipe, user, type, rating, content)
    }
}
