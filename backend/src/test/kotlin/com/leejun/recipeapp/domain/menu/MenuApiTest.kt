package com.leejun.recipeapp.domain.menu

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.auth.service.UserService
import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MainWay
import com.leejun.recipeapp.domain.menu.entity.Menu
import com.leejun.recipeapp.domain.menu.entity.MenuAction
import com.leejun.recipeapp.domain.menu.repository.MenuEventRepository
import com.leejun.recipeapp.domain.menu.repository.MenuRepository
import com.leejun.recipeapp.domain.menu.service.MenuService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class MenuApiTest {

    @Autowired lateinit var menuService: MenuService
    @Autowired lateinit var userService: UserService
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var menuRepository: MenuRepository
    @Autowired lateinit var menuEventRepository: MenuEventRepository

    @Test
    fun `chosen menu is not recommended again and records are deleted on withdrawal`() {
        val user = userRepository.save(User.create("menu@example.com", "pw", "menu"))
        val chosen = menuRepository.save(Menu.create("치킨", Cuisine.WESTERN, MainWay.ORDER, dinner = true))
        menuRepository.save(Menu.create("피자", Cuisine.WESTERN, MainWay.ORDER, dinner = true))

        menuService.record(user.id, chosen.id, MenuAction.ORDER)

        repeat(20) { assertEquals("피자", menuService.recommend(user.id, Cuisine.WESTERN, emptyList()).name) }

        userService.withdraw(user.id)

        assertEquals(0, menuEventRepository.count())
    }
}
