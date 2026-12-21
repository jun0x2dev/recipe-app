package com.leejun.recipeapp.domain.menu.controller

import com.leejun.recipeapp.domain.menu.dto.MenuEventRequest
import com.leejun.recipeapp.domain.menu.dto.MenuResponse
import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.service.MenuService
import com.leejun.recipeapp.global.response.ApiResponse
import jakarta.validation.Valid
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/menus")
class MenuController(private val menuService: MenuService) {

    @GetMapping("/recommend")
    fun recommend(
        authentication: Authentication,
        @RequestParam(required = false) cuisine: Cuisine?,
        @RequestParam(required = false) exclude: List<Long>?
    ): ApiResponse<MenuResponse> =
        ApiResponse.ok(menuService.recommend(authentication.principal as Long, cuisine, exclude.orEmpty()))

    @PostMapping("/{id}/events")
    fun record(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: MenuEventRequest
    ): ApiResponse<Unit> {
        menuService.record(authentication.principal as Long, id, request.action!!)
        return ApiResponse.ok(Unit)
    }
}
