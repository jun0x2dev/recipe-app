package com.leejun.recipeapp.domain.group.repository

import com.leejun.recipeapp.domain.group.entity.GroupMember
import com.leejun.recipeapp.domain.group.entity.GroupRecipe
import com.leejun.recipeapp.domain.group.entity.RecipeGroup
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface RecipeGroupRepository : JpaRepository<RecipeGroup, Long> {

    fun findByInviteCode(inviteCode: String): RecipeGroup?

    @Modifying
    @Query("DELETE FROM RecipeGroup g WHERE g.id NOT IN (SELECT m.group.id FROM GroupMember m)")
    fun deleteEmpty()
}

interface MemberCount {
    val groupId: Long
    val count: Long
}

interface GroupMemberRepository : JpaRepository<GroupMember, Long> {

    fun findByGroupIdAndUserId(groupId: Long, userId: Long): GroupMember?

    fun countByGroupId(groupId: Long): Long

    fun countByUserId(userId: Long): Long

    @Query("SELECT m FROM GroupMember m JOIN FETCH m.group WHERE m.user.id = :userId ORDER BY m.id DESC")
    fun findAllByUserId(userId: Long): List<GroupMember>

    @Query("SELECT m FROM GroupMember m JOIN FETCH m.user WHERE m.group.id = :groupId ORDER BY m.id ASC")
    fun findAllByGroupId(groupId: Long): List<GroupMember>

    @Query("SELECT m.group.id AS groupId, COUNT(m) AS count FROM GroupMember m WHERE m.group.id IN :groupIds GROUP BY m.group.id")
    fun countMembers(groupIds: List<Long>): List<MemberCount>

    @Modifying
    @Query("DELETE FROM GroupMember m WHERE m.user.id = :userId")
    fun deleteAllByUserId(userId: Long)
}

// 남의 레시피는 공개일 때만, 비공개는 작성자가 직접 담았을 때만 보인다. 어느 쪽이든 차단 관계면 감춘다.
private const val VISIBLE = """
    r.deletedAt IS NULL
    AND r.user.status = com.leejun.recipeapp.domain.auth.entity.UserStatus.ACTIVE
    AND (r.visibility = com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility.PUBLIC OR g.addedBy.id = r.user.id)
    AND r.user.id NOT IN (SELECT b.blocked.id FROM UserBlock b WHERE b.blocker.id = :userId)
    AND r.user.id NOT IN (SELECT b.blocker.id FROM UserBlock b WHERE b.blocked.id = :userId)
    AND g.addedBy.id NOT IN (SELECT b.blocked.id FROM UserBlock b WHERE b.blocker.id = :userId)
"""

interface GroupRecipeRepository : JpaRepository<GroupRecipe, Long> {

    @Query(
        value = "SELECT g FROM GroupRecipe g JOIN FETCH g.recipe r JOIN FETCH r.user JOIN FETCH g.addedBy WHERE g.group.id = :groupId AND " + VISIBLE + " ORDER BY g.createdAt DESC, g.id DESC",
        countQuery = "SELECT COUNT(g) FROM GroupRecipe g JOIN g.recipe r WHERE g.group.id = :groupId AND " + VISIBLE
    )
    fun findVisible(userId: Long, groupId: Long, pageable: Pageable): Page<GroupRecipe>

    /** - 내가 속한 그룹을 통해 이 레시피를 볼 수 있는지 센다. */
    @Query(
        "SELECT COUNT(g) FROM GroupRecipe g JOIN g.recipe r WHERE r.id = :recipeId AND g.group.id IN " +
            "(SELECT m.group.id FROM GroupMember m WHERE m.user.id = :userId) AND " + VISIBLE
    )
    fun countSharedWith(userId: Long, recipeId: Long): Long

    fun findByGroupIdAndRecipeId(groupId: Long, recipeId: Long): GroupRecipe?

    @Modifying
    @Query("DELETE FROM GroupRecipe g WHERE g.group.id = :groupId AND g.addedBy.id = :userId")
    fun deleteAllAddedBy(groupId: Long, userId: Long)

    @Modifying
    @Query("DELETE FROM GroupRecipe g WHERE g.group.id = :groupId AND g.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId)")
    fun deleteAllAuthoredBy(groupId: Long, userId: Long)

    @Modifying
    @Query("DELETE FROM GroupRecipe g WHERE g.addedBy.id = :userId OR g.recipe.id IN (SELECT r.id FROM Recipe r WHERE r.user.id = :userId)")
    fun deleteAllRelatedToUser(userId: Long)
}
