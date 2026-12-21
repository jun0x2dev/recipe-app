package com.leejun.recipeapp.domain.menu.dto

import com.leejun.recipeapp.domain.menu.entity.Cuisine
import com.leejun.recipeapp.domain.menu.entity.MainWay
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CreateMenuRequest(
    @field:NotBlank(message = "메뉴 이름을 입력해주세요.")
    @field:Size(max = 50, message = "메뉴 이름은 50자 이하여야 합니다.")
    val name: String,
    @field:NotNull(message = "종류를 선택해주세요.")
    val cuisine: Cuisine?,
    @field:NotNull(message = "해먹기와 배달 중에 선택해주세요.")
    val mainWay: MainWay?,
    val breakfast: Boolean = false,
    val lunch: Boolean = false,
    val dinner: Boolean = false,
    val night: Boolean = false
) {
    // 시간대가 하나도 없으면 가중치를 받지 못하는 메뉴가 된다.
    @get:AssertTrue(message = "먹는 시간대를 하나 이상 선택해주세요.")
    val hasMealTime: Boolean get() = breakfast || lunch || dinner || night
}
