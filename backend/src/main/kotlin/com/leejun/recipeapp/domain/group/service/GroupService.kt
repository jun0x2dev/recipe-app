package com.leejun.recipeapp.domain.group.service

import com.leejun.recipeapp.domain.group.dto.GroupDetailResponse
import com.leejun.recipeapp.domain.group.dto.GroupSummaryResponse
import org.springframework.data.domain.Pageable

interface GroupService {

    fun getMyGroups(userId: Long): List<GroupSummaryResponse>

    /** - 만든 사람을 첫 멤버로 넣고 그룹 id를 돌려준다. */
    fun create(userId: Long, name: String): Long

    /** - 이미 들어와 있으면 그대로 성공이다. 그룹 id를 돌려준다. */
    fun join(userId: Long, code: String): Long

    fun getGroup(userId: Long, groupId: Long, pageable: Pageable): GroupDetailResponse

    fun addRecipe(userId: Long, groupId: Long, recipeId: Long)

    fun removeRecipe(userId: Long, groupId: Long, recipeId: Long)

    fun leave(userId: Long, groupId: Long)

    /** - 탈퇴하는 사용자의 참여 기록과 담은 레시피를 지운다. */
    fun purgeUser(userId: Long)
}
