package com.leejun.recipeapp.domain.menu.service

import com.leejun.recipeapp.domain.menu.dto.MenuResponse
import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MenuAction

interface MenuService {

    fun recommend(userId: Long, cuisine: Cuisine?, exclude: List<Long>): MenuResponse

    fun record(userId: Long, menuId: Long, action: MenuAction)
}
