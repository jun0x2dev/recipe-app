package com.leejun.recipeapp.domain.auth.service

import com.leejun.recipeapp.domain.auth.dto.MeResponse

/**
 * - 사용자 계정 관리 기능을 정의한다.
 */
interface UserService {

    fun withdraw(userId: Long)

    /** - 접속 시각을 남긴다. */
    fun touch(userId: Long)

    fun getMe(userId: Long): MeResponse
}
