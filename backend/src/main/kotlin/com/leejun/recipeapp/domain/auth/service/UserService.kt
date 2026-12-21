package com.leejun.recipeapp.domain.auth.service

/**
 * - 사용자 계정 관리 기능을 정의한다.
 */
interface UserService {

    fun withdraw(userId: Long)
}
