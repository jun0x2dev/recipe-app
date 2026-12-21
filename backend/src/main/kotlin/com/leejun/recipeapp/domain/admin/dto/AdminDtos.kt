package com.leejun.recipeapp.domain.admin.dto

/**
 * - 접속자 수는 마지막 접속 시각 기준이다. 다운로드 수는 서버가 알 수 없어 없다.
 */
data class StatsResponse(
    val activeNow: Long,
    val activeToday: Long,
    val activeInPeriod: Long,
    val activeInMonth: Long,
    val activeEver: Long,
    val members: Long,
    val newInPeriod: Long,
    val recipes: Long,
    val pendingReports: Long
)

data class SuspendedUserResponse(val userId: Long, val nickname: String)
