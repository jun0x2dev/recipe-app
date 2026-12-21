package com.leejun.recipeapp.domain.admin.service

import com.leejun.recipeapp.domain.admin.dto.StatsResponse
import com.leejun.recipeapp.domain.admin.dto.SuspendedUserResponse

interface AdminService {

    fun getStats(days: Int): StatsResponse

    /** - 이용을 정지한다. 로그인과 토큰 재발급이 막히고 공개 레시피가 숨겨진다. */
    fun suspend(userId: Long)

    fun unsuspend(userId: Long)

    fun getSuspendedUsers(): List<SuspendedUserResponse>
}
