package com.leejun.recipeapp.domain.menu.service.impl

import com.leejun.recipeapp.domain.menu.entity.Menu
import com.leejun.recipeapp.domain.menu.dto.CreateMenuRequest
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.menu.MenuPicker
import com.leejun.recipeapp.domain.menu.dto.MenuResponse
import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MenuAction
import com.leejun.recipeapp.domain.menu.entity.MenuEvent
import com.leejun.recipeapp.domain.menu.repository.MenuEventRepository
import com.leejun.recipeapp.domain.menu.repository.MenuRepository
import com.leejun.recipeapp.domain.menu.service.MenuService
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.domain.recipe.service.RecipeCategoryClassifier
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Service
@Transactional(readOnly = true)
class MenuServiceImpl(
    private val menuRepository: MenuRepository,
    private val menuEventRepository: MenuEventRepository,
    private val userRepository: UserRepository,
    private val recipeRepository: RecipeRepository,
    private val categoryClassifier: RecipeCategoryClassifier
) : MenuService {

    @Transactional
    override fun create(request: CreateMenuRequest) {
        val name = request.name.trim()
        if (menuRepository.existsByName(name)) throw CustomException(ErrorCode.MENU_ALREADY_EXISTS)
        menuRepository.save(
            Menu.create(
                name, request.cuisine!!, request.mainWay!!,
                request.breakfast, request.lunch, request.dinner, request.night
            )
        )
    }

    override fun recommend(userId: Long, cuisine: Cuisine?, exclude: List<Long>): MenuResponse {
        // ponytail: 메뉴가 수십~수백 개라 전부 읽어 메모리에서 고른다. 수천 개가 되면 쿼리에서 거른다.
        val menus = menuRepository.findAll().filter { cuisine == null || it.cuisine == cuisine }
        val now = LocalDateTime.now()
        val events = menuEventRepository.findAllByUserIdAndCreatedAtAfter(userId, now.minusDays(30))

        val chosenRecently = events
            .filter { it.action != MenuAction.SKIP && it.createdAt.isAfter(now.minusDays(3)) }
            .map { it.menu.id }
            .toSet()
        val oftenSkipped = events.filter { it.action == MenuAction.SKIP }
            .groupingBy { it.menu.id }
            .eachCount()
            .filterValues { it >= 3 }
            .keys

        val categoryIds = recipeRepository.findPreferredCategoryIds(userId).toSet()
        val titles = recipeRepository.findPreferredTitles(userId)
        val preferred = menus.filter { menu ->
            if (MenuPicker.appearsIn(menu.name, titles)) return@filter true
            val category = categoryClassifier.classify(menu.name)
            category != null && category.name != "기타" && category.id in categoryIds
        }.map { it.id }.toSet()

        // 서버 시간대와 관계없이 한국 시간으로 끼니를 정한다.
        val time = LocalTime.now(ZoneId.of("Asia/Seoul"))
        val menu = MenuPicker.pick(menus, exclude, chosenRecently, time, preferred, oftenSkipped)
            ?: throw CustomException(ErrorCode.MENU_NOT_FOUND)

        return MenuResponse.from(menu)
    }

    @Transactional
    override fun record(userId: Long, menuId: Long, action: MenuAction) {
        val user = userRepository.findByIdAndDeletedAtIsNull(userId)
            ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
        val menu = menuRepository.findByIdOrNull(menuId)
            ?: throw CustomException(ErrorCode.MENU_NOT_FOUND)

        menuEventRepository.save(MenuEvent.create(user, menu, action))
    }
}
