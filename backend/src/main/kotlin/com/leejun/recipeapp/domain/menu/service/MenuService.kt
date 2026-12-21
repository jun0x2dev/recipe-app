package com.leejun.recipeapp.domain.menu.service

import com.leejun.recipeapp.domain.menu.dto.CreateMenuRequest

import com.leejun.recipeapp.domain.menu.dto.MenuResponse
import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MenuAction

interface MenuService {

    /** - 추천 후보 메뉴를 추가한다. */
    fun create(request: CreateMenuRequest)


    fun recommend(userId: Long, cuisine: Cuisine?, exclude: List<Long>): MenuResponse

    fun record(userId: Long, menuId: Long, action: MenuAction)
}
