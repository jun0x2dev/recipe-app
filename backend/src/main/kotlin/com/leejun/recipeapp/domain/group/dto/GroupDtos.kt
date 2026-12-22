package com.leejun.recipeapp.domain.group.dto

import com.leejun.recipeapp.domain.group.entity.GroupRecipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.data.domain.Page

data class CreateGroupRequest(
    @field:NotBlank(message = "그룹 이름을 입력해주세요.")
    @field:Size(max = 30, message = "그룹 이름은 30자까지입니다.")
    val name: String
)

data class JoinGroupRequest(
    @field:NotBlank(message = "초대 코드를 입력해주세요.")
    val code: String
)

data class GroupSummaryResponse(val id: Long, val name: String, val memberCount: Long)

data class GroupMemberResponse(val userId: Long, val nickname: String)

data class GroupRecipeResponse(
    val recipeId: Long,
    val title: String,
    val cookingTimeMinutes: Int?,
    val visibility: RecipeVisibility,
    val addedByNickname: String,
    val canRemove: Boolean
) {
    companion object {
        fun from(item: GroupRecipe, viewerId: Long) = GroupRecipeResponse(
            item.recipe.id, item.recipe.title, item.recipe.cookingTimeMinutes, item.recipe.visibility,
            item.addedBy.nickname, item.addedBy.id == viewerId || item.recipe.user.id == viewerId
        )
    }
}

data class GroupDetailResponse(
    val id: Long,
    val name: String,
    val inviteCode: String,
    val members: List<GroupMemberResponse>,
    val recipes: Page<GroupRecipeResponse>
)
