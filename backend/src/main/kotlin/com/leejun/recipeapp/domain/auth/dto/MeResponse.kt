package com.leejun.recipeapp.domain.auth.dto

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.entity.UserRole

data class MeResponse(val id: Long, val nickname: String, val role: UserRole) {
    companion object {
        fun from(user: User) = MeResponse(user.id, user.nickname, user.role)
    }
}
