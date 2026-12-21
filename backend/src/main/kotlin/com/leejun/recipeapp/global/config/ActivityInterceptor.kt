package com.leejun.recipeapp.global.config

import com.leejun.recipeapp.domain.auth.service.UserService
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Configuration
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.util.concurrent.ConcurrentHashMap

/**
 * - 인증된 요청의 접속 시각을 사용자당 1분에 한 번만 남긴다. 기록에 실패해도 요청은 처리한다.
 */
@Configuration
class ActivityInterceptor(private val userService: UserService) : HandlerInterceptor, WebMvcConfigurer {

    private val log = LoggerFactory.getLogger(javaClass)

    // ponytail: 서버 한 대의 메모리 기준이다. 여러 대면 같은 사용자를 각각 한 번씩 더 쓸 뿐이다.
    private val written = ConcurrentHashMap<Long, Long>()

    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(this)
    }

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val userId = SecurityContextHolder.getContext().authentication?.principal as? Long ?: return true
        val now = System.currentTimeMillis()
        if (now - (written[userId] ?: 0) < 60_000) return true
        written[userId] = now
        runCatching { userService.touch(userId) }
            .onFailure { log.warn("Failed to record activity: userId={}", userId, it) }
        return true
    }
}
