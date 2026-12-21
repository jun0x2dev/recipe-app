package com.leejun.recipeapp.domain.menu

import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MainWay
import com.leejun.recipeapp.domain.menu.entity.Menu
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalTime
import kotlin.random.Random

class MenuPickerTest {

    private val dinner = Menu.create("저녁", Cuisine.KOREAN, MainWay.COOK, dinner = true)
    private val morning = Menu.create("아침", Cuisine.KOREAN, MainWay.COOK, breakfast = true)
    private val evening = LocalTime.of(18, 0)

    @Test
    fun `menu fitting the time is picked about twice as often`() {
        val random = Random(1)
        val picks = (1..3000).count {
            MenuPicker.pick(listOf(dinner, morning), emptyList(), emptySet(), evening, emptySet(), emptySet(), random) === dinner
        }

        assertTrue(picks in 1850..2150, "dinner picked $picks times")
    }

    @Test
    fun `menu name in a recipe title counts as preference regardless of spacing`() {
        assertTrue(MenuPicker.appearsIn("토마토 파스타", listOf("원팬 토마토파스타")))
        assertTrue(!MenuPicker.appearsIn("치킨", listOf("김치찌개")))
    }

    @Test
    fun `falls back instead of returning nothing when everything is excluded`() {
        val picked = MenuPicker.pick(listOf(dinner), listOf(dinner.id), setOf(dinner.id), evening, emptySet(), emptySet())

        assertEquals("저녁", picked?.name)
    }
}
