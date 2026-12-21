package com.leejun.recipeapp.domain.ai

import com.leejun.recipeapp.global.exception.CustomException
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class AiRateLimiterTest {

    @Test
    fun `limits each user within the window`() {
        val limiter = AiRateLimiter(maxRequests = 2, windowMillis = 1000)

        limiter.acquire(1L, now = 0)
        limiter.acquire(1L, now = 500)
        assertThrows(CustomException::class.java) { limiter.acquire(1L, now = 999) }
        limiter.acquire(2L, now = 999)
        limiter.acquire(1L, now = 1000)
    }
}
