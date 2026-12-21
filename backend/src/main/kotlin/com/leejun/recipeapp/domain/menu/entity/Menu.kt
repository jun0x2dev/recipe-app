package com.leejun.recipeapp.domain.menu.entity

import jakarta.persistence.*

enum class Cuisine { KOREAN, CHINESE, JAPANESE, WESTERN, SNACK }

enum class MainWay { COOK, ORDER }

/**
 * - 추천할 수 있는 메뉴다. mainWay는 주로 해 먹는지 시켜 먹는지를 나타낸다.
 */
@Entity
@Table(name = "menus")
class Menu private constructor(
    @Column(nullable = false, unique = true, length = 50)
    val name: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val cuisine: Cuisine,

    @Column(nullable = false)
    val breakfast: Boolean,

    @Column(nullable = false)
    val lunch: Boolean,

    @Column(nullable = false)
    val dinner: Boolean,

    @Column(nullable = false)
    val night: Boolean,

    @Enumerated(EnumType.STRING)
    @Column(name = "main_way", nullable = false, length = 10)
    val mainWay: MainWay
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    companion object {
        fun create(
            name: String,
            cuisine: Cuisine,
            mainWay: MainWay,
            breakfast: Boolean = false,
            lunch: Boolean = false,
            dinner: Boolean = false,
            night: Boolean = false
        ): Menu = Menu(name, cuisine, breakfast, lunch, dinner, night, mainWay)
    }
}
