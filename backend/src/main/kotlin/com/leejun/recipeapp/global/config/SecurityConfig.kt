package com.leejun.recipeapp.global.config

import com.leejun.recipeapp.global.security.JwtAuthenticationFilter
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

/**
 * - Spring Security 전역 정책을 정의한다.
 * - 인증 API와 actuator 일부 경로는 공개하고, 나머지는 JWT 인증을 요구한다.
 * - 관리자 API는 ADMIN 권한을 가진 토큰만 접근할 수 있도록 제한한다.
 */
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter,
    @Value("\${cors.allowed-origins}") private val corsAllowedOrigins: List<String>
) {

    /**
     * - HTTP 보안 필터 체인을 구성한다.
     * - 세션을 사용하지 않는 stateless API 인증 방식을 적용한다.
     * - JWT 필터를 UsernamePasswordAuthenticationFilter 앞에 배치한다.
     */
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        return http
            .cors { }
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            // 토큰이 없거나 만료되면 401, 권한이 부족하면 403으로 구분한다. 앱은 401에서 토큰을 재발급한다.
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/api/v1/auth/**").permitAll()
                    .requestMatchers("/r/*", "/.well-known/apple-app-site-association").permitAll()
                    .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                    .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                    .anyRequest().authenticated()
            }
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)
            .build()
    }

    /**
     * - 사용자 비밀번호 암호화에 사용할 PasswordEncoder를 제공한다.
     * - 현재 구현은 BCrypt를 사용한다.
     */
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    /**
     * - 로컬 모바일 웹 개발 서버에서 백엔드 인증 API를 호출할 수 있게 CORS를 허용한다.
     * - 허용 출처는 CORS_ALLOWED_ORIGINS 환경변수로 바꾼다. 네이티브 앱에는 CORS가 적용되지 않는다.
     * - Authorization 헤더는 추후 인증된 API 호출 연결을 위해 미리 허용한다.
     */
    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val configuration = CorsConfiguration().apply {
            allowedOrigins = corsAllowedOrigins
            allowedMethods = listOf(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
            )
            allowedHeaders = listOf("Authorization", "Content-Type")
            allowCredentials = false
        }

        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", configuration)
        }
    }
}
