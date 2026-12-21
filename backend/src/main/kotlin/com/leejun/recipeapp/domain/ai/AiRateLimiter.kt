package com.leejun.recipeapp.domain.ai

import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

/**
 * - 사용자별 AI 호출 횟수를 제한한다. LLM 호출은 느리고 비용이 크다.
 */
@Component
class AiRateLimiter(
    @Value("\${ai-worker.rate-limit.max-requests:10}") private val maxRequests: Int,
    @Value("\${ai-worker.rate-limit.window-ms:600000}") private val windowMillis: Long
) {
    // ponytail: 서버 한 대의 메모리에만 기록한다. 여러 대로 늘리면 Redis 같은 공유 저장소로 옮긴다.
    private val requests = ConcurrentHashMap<Long, ArrayDeque<Long>>()

    fun acquire(userId: Long, now: Long = System.currentTimeMillis()) {
        requests.compute(userId) { _, previous ->
            val times = previous ?: ArrayDeque()
            while (times.isNotEmpty() && times.first() <= now - windowMillis) times.removeFirst()
            if (times.size >= maxRequests) throw CustomException(ErrorCode.AI_RATE_LIMITED)
            times.addLast(now)
            times
        }
    }
}
