package com.leejun.recipeapp.domain.menu.repository

import com.leejun.recipeapp.domain.menu.entity.MenuEvent
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.LocalDateTime

interface MenuEventRepository : JpaRepository<MenuEvent, Long> {

    fun findAllByUserIdAndCreatedAtAfter(userId: Long, after: LocalDateTime): List<MenuEvent>

    @Modifying
    @Query("DELETE FROM MenuEvent e WHERE e.user.id = :userId")
    fun deleteAllByUserId(userId: Long)
}
