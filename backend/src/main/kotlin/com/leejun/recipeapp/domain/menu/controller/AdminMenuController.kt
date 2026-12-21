package com.leejun.recipeapp.domain.menu.controller

import com.leejun.recipeapp.domain.menu.dto.CreateMenuRequest
import com.leejun.recipeapp.domain.menu.service.MenuService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/admin/menus")
class AdminMenuController(private val menuService: MenuService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateMenuRequest) {
        menuService.create(request)
    }
}
