package com.leejun.recipeapp.domain.group.service.impl

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.group.dto.*
import com.leejun.recipeapp.domain.group.entity.GroupMember
import com.leejun.recipeapp.domain.group.entity.GroupRecipe
import com.leejun.recipeapp.domain.group.entity.RecipeGroup
import com.leejun.recipeapp.domain.group.repository.GroupMemberRepository
import com.leejun.recipeapp.domain.group.repository.GroupRecipeRepository
import com.leejun.recipeapp.domain.group.repository.RecipeGroupRepository
import com.leejun.recipeapp.domain.group.service.GroupService
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom

private const val MAX_GROUPS = 20
private const val MAX_MEMBERS = 30
// 헷갈리는 0, O, 1, I는 뺀다.
private const val CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

@Service
@Transactional(readOnly = true)
class GroupServiceImpl(
    private val groupRepository: RecipeGroupRepository,
    private val memberRepository: GroupMemberRepository,
    private val groupRecipeRepository: GroupRecipeRepository,
    private val recipeService: RecipeService,
    private val userRepository: UserRepository
) : GroupService {

    private val log = LoggerFactory.getLogger(javaClass)
    private val random = SecureRandom()

    override fun getMyGroups(userId: Long): List<GroupSummaryResponse> {
        val groups = memberRepository.findAllByUserId(userId).map { it.group }
        val counts = memberRepository.countMembers(groups.map { it.id }).associate { it.groupId to it.count }
        return groups.map { GroupSummaryResponse(it.id, it.name, counts[it.id] ?: 0) }
    }

    @Transactional
    override fun create(userId: Long, name: String): Long {
        val user = findUser(userId)
        requireRoomForUser(userId)
        // ponytail: 32^8 중 하나라 겹칠 일이 거의 없다. 겹치면 unique 제약에 걸려 다시 만들면 된다.
        val code = (1..8).map { CODE_LETTERS[random.nextInt(CODE_LETTERS.length)] }.joinToString("")
        val group = groupRepository.save(RecipeGroup.create(name.trim(), code))
        memberRepository.save(GroupMember.create(group, user))
        log.info("Group created: groupId={}", group.id)
        return group.id
    }

    @Transactional
    override fun join(userId: Long, code: String): Long {
        val group = groupRepository.findByInviteCode(code.trim().uppercase())
            ?: throw CustomException(ErrorCode.GROUP_NOT_FOUND)
        if (memberRepository.findByGroupIdAndUserId(group.id, userId) == null) {
            requireRoomForUser(userId)
            if (memberRepository.countByGroupId(group.id) >= MAX_MEMBERS) throw CustomException(ErrorCode.GROUP_LIMIT_EXCEEDED)
            memberRepository.save(GroupMember.create(group, findUser(userId)))
        }
        return group.id
    }

    override fun getGroup(userId: Long, groupId: Long, pageable: Pageable): GroupDetailResponse {
        val group = membership(userId, groupId).group
        return GroupDetailResponse(
            group.id,
            group.name,
            group.inviteCode,
            memberRepository.findAllByGroupId(groupId).map { GroupMemberResponse(it.user.id, it.user.nickname) },
            groupRecipeRepository.findVisible(userId, groupId, pageable).map { GroupRecipeResponse.from(it, userId) }
        )
    }

    @Transactional
    override fun addRecipe(userId: Long, groupId: Long, recipeId: Long) {
        val member = membership(userId, groupId)
        val recipe = recipeService.findAccessible(userId, recipeId)
        val isAuthor = recipe.user.id == userId
        // 남의 비공개 레시피는 다른 그룹에서 볼 수 있어도 옮겨 담지 못한다.
        if (!isAuthor && recipe.visibility != RecipeVisibility.PUBLIC) throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)

        val existing = groupRecipeRepository.findByGroupIdAndRecipeId(groupId, recipeId)
        if (existing == null) {
            groupRecipeRepository.save(GroupRecipe.create(member.group, recipe, findUser(userId)))
        } else if (isAuthor) {
            existing.takeOver(recipe.user)
        }
    }

    @Transactional
    override fun removeRecipe(userId: Long, groupId: Long, recipeId: Long) {
        membership(userId, groupId)
        val item = groupRecipeRepository.findByGroupIdAndRecipeId(groupId, recipeId) ?: return
        if (item.addedBy.id != userId && item.recipe.user.id != userId) throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)
        groupRecipeRepository.delete(item)
    }

    @Transactional
    override fun leave(userId: Long, groupId: Long) {
        val member = membership(userId, groupId)
        // 내가 담은 것과 내가 쓴 레시피를 함께 거둬 간다.
        groupRecipeRepository.deleteAllAddedBy(groupId, userId)
        groupRecipeRepository.deleteAllAuthoredBy(groupId, userId)
        memberRepository.delete(member)
        memberRepository.flush()
        if (memberRepository.countByGroupId(groupId) == 0L) {
            groupRecipeRepository.flush()
            groupRepository.deleteEmpty()
        }
    }

    @Transactional
    override fun purgeUser(userId: Long) {
        groupRecipeRepository.deleteAllRelatedToUser(userId)
        memberRepository.deleteAllByUserId(userId)
        groupRepository.deleteEmpty()
    }

    // 멤버가 아니면 그룹이 있는지도 알려 주지 않는다.
    private fun membership(userId: Long, groupId: Long): GroupMember =
        memberRepository.findByGroupIdAndUserId(groupId, userId) ?: throw CustomException(ErrorCode.GROUP_NOT_FOUND)

    private fun requireRoomForUser(userId: Long) {
        if (memberRepository.countByUserId(userId) >= MAX_GROUPS) throw CustomException(ErrorCode.GROUP_LIMIT_EXCEEDED)
    }

    private fun findUser(userId: Long): User =
        userRepository.findByIdAndDeletedAtIsNull(userId) ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
}
