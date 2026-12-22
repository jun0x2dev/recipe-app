package com.leejun.recipeapp.domain.group.controller

import com.leejun.recipeapp.domain.group.dto.CreateGroupRequest
import com.leejun.recipeapp.domain.group.dto.GroupDetailResponse
import com.leejun.recipeapp.domain.group.dto.GroupSummaryResponse
import com.leejun.recipeapp.domain.group.dto.JoinGroupRequest
import com.leejun.recipeapp.domain.group.service.GroupService
import com.leejun.recipeapp.global.response.ApiResponse
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/groups")
class GroupController(private val groupService: GroupService) {

    @GetMapping
    fun myGroups(authentication: Authentication): ApiResponse<List<GroupSummaryResponse>> =
        ApiResponse.ok(groupService.getMyGroups(userId(authentication)))

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(authentication: Authentication, @Valid @RequestBody request: CreateGroupRequest): ApiResponse<Long> =
        ApiResponse.ok(groupService.create(userId(authentication), request.name))

    @PostMapping("/join")
    fun join(authentication: Authentication, @Valid @RequestBody request: JoinGroupRequest): ApiResponse<Long> =
        ApiResponse.ok(groupService.join(userId(authentication), request.code))

    @GetMapping("/{id}")
    fun group(
        authentication: Authentication,
        @PathVariable id: Long,
        @RequestParam(defaultValue = "0") page: Int
    ): ApiResponse<GroupDetailResponse> =
        ApiResponse.ok(groupService.getGroup(userId(authentication), id, PageRequest.of(page.coerceAtLeast(0), 20)))

    @PostMapping("/{id}/recipes/{recipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun addRecipe(authentication: Authentication, @PathVariable id: Long, @PathVariable recipeId: Long) {
        groupService.addRecipe(userId(authentication), id, recipeId)
    }

    @DeleteMapping("/{id}/recipes/{recipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeRecipe(authentication: Authentication, @PathVariable id: Long, @PathVariable recipeId: Long) {
        groupService.removeRecipe(userId(authentication), id, recipeId)
    }

    @DeleteMapping("/{id}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun leave(authentication: Authentication, @PathVariable id: Long) {
        groupService.leave(userId(authentication), id)
    }

    private fun userId(authentication: Authentication) = authentication.principal as Long
}
