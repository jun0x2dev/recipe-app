package com.leejun.recipeapp.domain.menu.entity

import com.leejun.recipeapp.domain.auth.entity.User
import jakarta.persistence.*
import java.time.LocalDateTime

enum class MenuAction { SKIP, COOK, ORDER }

/**
 * - 추천된 메뉴를 넘겼는지, 해먹기나 시켜먹기를 골랐는지에 대한 기록이다.
 */
@Entity
@Table(name = "menu_events")
class MenuEvent private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "menu_id", nullable = false)
    val menu: Menu,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    val action: MenuAction
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()

    companion object {
        fun create(user: User, menu: Menu, action: MenuAction): MenuEvent = MenuEvent(user, menu, action)
    }
}
