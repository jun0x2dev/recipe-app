package com.leejun.recipeapp.domain.auth.controller

import com.leejun.recipeapp.domain.auth.dto.MeResponse
import com.leejun.recipeapp.domain.auth.service.UserService
import com.leejun.recipeapp.global.response.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/**
 * - 로그인한 사용자 본인의 계정 API다.
 */
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/me")
    fun me(authentication: Authentication): ApiResponse<MeResponse> =
        ApiResponse.ok(userService.getMe(authentication.principal as Long))

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun withdraw(authentication: Authentication) {
        userService.withdraw(authentication.principal as Long)
    }
}
