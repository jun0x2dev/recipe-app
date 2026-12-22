package com.leejun.recipeapp.domain.group

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.auth.service.UserService
import com.leejun.recipeapp.domain.group.repository.GroupMemberRepository
import com.leejun.recipeapp.domain.group.repository.RecipeGroupRepository
import com.leejun.recipeapp.domain.group.service.GroupService
import com.leejun.recipeapp.domain.moderation.service.ModerationService
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class GroupTest {

    @Autowired lateinit var groupService: GroupService
    @Autowired lateinit var recipeService: RecipeService
    @Autowired lateinit var moderationService: ModerationService
    @Autowired lateinit var userService: UserService
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var recipeRepository: RecipeRepository
    @Autowired lateinit var groupRepository: RecipeGroupRepository
    @Autowired lateinit var memberRepository: GroupMemberRepository

    private val page = PageRequest.of(0, 20)

    private fun user(name: String) = userRepository.save(User.create("$name@group.test", "pw", name))
    private fun secret(owner: User) =
        recipeRepository.save(Recipe.create(owner, "비밀 레시피", null, null, null, RecipeVisibility.PRIVATE))
    private fun inviteCode(userId: Long, groupId: Long) = groupService.getGroup(userId, groupId, page).inviteCode
    private fun fails(code: ErrorCode, block: () -> Unit) =
        assertEquals(code, assertThrows(CustomException::class.java) { block() }.errorCode)

    @Test
    fun `members see a private recipe only while its author shares it`() {
        val author = user("gauthor")
        val friend = user("gfriend")
        val stranger = user("gstranger")
        val recipe = secret(author)
        val group = groupService.create(author.id, "우리집")
        groupService.join(friend.id, inviteCode(author.id, group).lowercase())

        fails(ErrorCode.GROUP_NOT_FOUND) { groupService.getGroup(stranger.id, group, page) }
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { recipeService.getRecipe(friend.id, recipe.id) }
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { groupService.addRecipe(friend.id, group, recipe.id) }

        groupService.addRecipe(author.id, group, recipe.id)
        assertEquals("비밀 레시피", recipeService.getRecipe(friend.id, recipe.id).title)
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { recipeService.getRecipe(stranger.id, recipe.id) }
        // 친구가 만든 다른 그룹으로 옮겨 담을 수 없다.
        val other = groupService.create(friend.id, "친구방")
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { groupService.addRecipe(friend.id, other, recipe.id) }

        groupService.leave(author.id, group)
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { recipeService.getRecipe(friend.id, recipe.id) }
    }

    @Test
    fun `a blocked member loses access and withdrawal empties the group`() {
        val author = user("gauthor2")
        val friend = user("gfriend2")
        val recipe = secret(author)
        val group = groupService.create(author.id, "둘이서")
        groupService.join(friend.id, inviteCode(author.id, group))
        groupService.addRecipe(author.id, group, recipe.id)

        moderationService.blockUser(author.id, friend.id)
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { recipeService.getRecipe(friend.id, recipe.id) }
        assertEquals(0, groupService.getGroup(friend.id, group, page).recipes.totalElements)

        userService.withdraw(author.id)
        assertEquals(1, memberRepository.countByGroupId(group))
        userService.withdraw(friend.id)
        assertEquals(false, groupRepository.existsById(group))
    }
}
