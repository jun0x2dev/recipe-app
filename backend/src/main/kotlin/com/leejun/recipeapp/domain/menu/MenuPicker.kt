package com.leejun.recipeapp.domain.menu

import com.leejun.recipeapp.domain.menu.entity.Menu
import java.time.LocalTime
import kotlin.random.Random

/**
 * - 점수에 비례한 확률로 메뉴 하나를 뽑는다. 가중치는 써 보면서 조정할 시작값이다.
 */
object MenuPicker {

    fun pick(
        menus: List<Menu>,
        skippedNow: List<Long>,
        chosenRecently: Set<Long>,
        time: LocalTime,
        preferred: Set<Long>,
        oftenSkipped: Set<Long>,
        random: Random = Random.Default
    ): Menu? {
        // 후보가 남지 않으면 제외 조건을 하나씩 푼다. 방금 넘긴 메뉴는 마지막까지 뺀다.
        val skipped = skippedNow.toSet()
        val last = skippedNow.lastOrNull()
        val pool = sequenceOf(
            menus.filter { it.id !in skipped && it.id !in chosenRecently },
            menus.filter { it.id != last && it.id !in chosenRecently },
            menus.filter { it.id != last },
            menus
        ).firstOrNull { it.isNotEmpty() } ?: return null

        val weights = pool.map { weight(it, time, preferred, oftenSkipped) }
        var point = random.nextDouble(weights.sum())
        pool.forEachIndexed { index, menu ->
            point -= weights[index]
            if (point < 0) return menu
        }
        return pool.last()
    }

    /** - "엄마표 토마토파스타"처럼 띄어쓰기가 달라도 제목에 메뉴 이름이 있으면 같다고 본다. */
    fun appearsIn(menuName: String, titles: List<String>): Boolean {
        val name = menuName.replace(" ", "")
        return titles.any { name in it.replace(" ", "") }
    }

    fun weight(menu: Menu, time: LocalTime, preferred: Set<Long>, oftenSkipped: Set<Long>): Double {
        var weight = 1.0
        val fitsTime = when (time.hour) {
            in 5..9 -> menu.breakfast
            in 10..14 -> menu.lunch
            in 15..20 -> menu.dinner
            else -> menu.night
        }
        if (fitsTime) weight *= 2.0
        if (menu.id in preferred) weight *= 1.5
        if (menu.id in oftenSkipped) weight *= 0.5
        return weight
    }
}
