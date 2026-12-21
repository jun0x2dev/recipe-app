package com.leejun.recipeapp.domain.menu.dto

import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MainWay
import com.leejun.recipeapp.domain.menu.entity.Menu
import com.leejun.recipeapp.domain.menu.entity.MenuAction
import jakarta.validation.constraints.NotNull

data class MenuResponse(val id: Long, val name: String, val cuisine: Cuisine, val mainWay: MainWay) {
    companion object {
        fun from(menu: Menu) = MenuResponse(menu.id, menu.name, menu.cuisine, menu.mainWay)
    }
}

data class MenuEventRequest(
    @field:NotNull(message = "동작을 선택해주세요.")
    val action: MenuAction?
)
