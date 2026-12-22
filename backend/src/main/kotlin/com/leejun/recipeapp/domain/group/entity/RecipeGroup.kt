package com.leejun.recipeapp.domain.group.entity

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * - 함께 보는 레시피함이다. 초대 코드를 아는 사람이 들어온다.
 */
@Entity
@Table(name = "recipe_groups")
class RecipeGroup private constructor(
    @Column(nullable = false, length = 30)
    val name: String,

    @Column(name = "invite_code", nullable = false, unique = true, length = 8)
    val inviteCode: String
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    companion object {
        fun create(name: String, inviteCode: String) = RecipeGroup(name, inviteCode)
    }
}

@Entity
@Table(name = "recipe_group_members", uniqueConstraints = [UniqueConstraint(columnNames = ["group_id", "user_id"])])
class GroupMember private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    val group: RecipeGroup,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    companion object {
        fun create(group: RecipeGroup, user: User) = GroupMember(group, user)
    }
}

@Entity
@Table(name = "recipe_group_recipes", uniqueConstraints = [UniqueConstraint(columnNames = ["group_id", "recipe_id"])])
class GroupRecipe private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    val group: RecipeGroup,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    val recipe: Recipe,

    addedBy: User
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by", nullable = false)
    var addedBy: User = addedBy
        private set

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()

    /** - 남이 담아 둔 레시피를 작성자가 다시 담으면, 작성자의 것으로 바꿔 비공개여도 보이게 한다. */
    fun takeOver(author: User) {
        addedBy = author
    }

    companion object {
        fun create(group: RecipeGroup, recipe: Recipe, addedBy: User) = GroupRecipe(group, recipe, addedBy)
    }
}
