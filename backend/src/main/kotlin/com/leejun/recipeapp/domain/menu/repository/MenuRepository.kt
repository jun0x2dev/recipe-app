package com.leejun.recipeapp.domain.menu.repository

import com.leejun.recipeapp.domain.menu.entity.Menu
import org.springframework.data.jpa.repository.JpaRepository

interface MenuRepository : JpaRepository<Menu, Long> {
    fun existsByName(name: String): Boolean
}
