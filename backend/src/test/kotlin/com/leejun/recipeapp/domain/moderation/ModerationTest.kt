package com.leejun.recipeapp.domain.moderation

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.leejun.recipeapp.global.security.JwtProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request

/**
 * - 신고, 차단, 신고 처리를 실제 DB와 보안 필터까지 거쳐 검증한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ModerationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var jwtProvider: JwtProvider

    private fun call(method: HttpMethod, path: String, token: String, body: Any? = null): Pair<Int, JsonNode?> {
        val builder = request(method, "/api/v1$path").header("Authorization", "Bearer $token")
        body?.let { builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(it)) }
        val response = mockMvc.perform(builder).andReturn().response
        val json = response.contentAsString.takeIf { it.isNotBlank() }?.let { objectMapper.readTree(it) }
        return response.status to json?.get("data")
    }

    private fun signUp(email: String): String =
        call(HttpMethod.POST, "/auth/signup", "", mapOf("email" to email, "password" to "Demo1234!pw", "nickname" to "tester"))
            .second!!["accessToken"].asText()

    private fun publicIds(token: String): List<Long> =
        call(HttpMethod.GET, "/recipes/public?size=100", token).second!!["content"].map { it["id"].asLong() }

    @Test
    fun `report, block, take down and withdraw`() {
        val author = signUp("author@example.com")
        val viewer = signUp("viewer@example.com")
        val admin = jwtProvider.generateAccessToken(1L, "admin@example.com", "ADMIN")
        val recipe = call(
            HttpMethod.POST, "/recipes", author,
            mapOf(
                "title" to "김치볶음밥",
                "visibility" to "PUBLIC",
                "ingredients" to listOf(mapOf("name" to "밥")),
                "steps" to listOf(mapOf("description" to "볶는다"))
            )
        ).second!!
        val id = recipe["id"].asLong()
        val authorId = recipe["userId"].asLong()
        val spam = mapOf("reason" to "SPAM")

        assertEquals(400, call(HttpMethod.POST, "/recipes/$id/report", author, spam).first)
        assertEquals(400, call(HttpMethod.POST, "/recipes/$id/report", viewer, mapOf("reason" to "NOPE")).first)
        assertEquals(201, call(HttpMethod.POST, "/recipes/$id/report", viewer, spam).first)
        assertEquals(409, call(HttpMethod.POST, "/recipes/$id/report", viewer, spam).first)
        assertEquals(403, call(HttpMethod.GET, "/admin/reports", viewer).first)
        assertEquals(id, call(HttpMethod.GET, "/admin/reports", admin).second!!["content"][0]["recipeId"].asLong())

        call(HttpMethod.POST, "/recipes/$id/like", viewer)
        assertEquals(400, call(HttpMethod.POST, "/users/$authorId/block", author).first)
        assertEquals(204, call(HttpMethod.POST, "/users/$authorId/block", viewer).first)
        assertEquals(204, call(HttpMethod.POST, "/users/$authorId/block", viewer).first)
        assertEquals(false, id in publicIds(viewer))
        assertEquals(0, call(HttpMethod.GET, "/recipes/liked", viewer).second!!["content"].size())
        assertEquals(404, call(HttpMethod.GET, "/recipes/$id", viewer).first)
        assertEquals(404, call(HttpMethod.POST, "/recipes/$id/like", viewer).first)
        assertEquals(1, call(HttpMethod.GET, "/users/me/blocks", viewer).second!!.size())

        assertEquals(204, call(HttpMethod.DELETE, "/users/$authorId/block", viewer).first)
        assertEquals(true, id in publicIds(viewer))

        assertEquals(204, call(HttpMethod.DELETE, "/admin/recipes/$id", admin).first)
        assertEquals(false, id in publicIds(viewer))
        assertEquals(0, call(HttpMethod.GET, "/admin/reports", admin).second!!["content"].size())

        // 신고와 차단 기록이 남아 있어도 양쪽 모두 탈퇴할 수 있어야 한다.
        call(HttpMethod.POST, "/users/$authorId/block", viewer)
        assertEquals(204, call(HttpMethod.DELETE, "/users/me", author).first)
        assertEquals(204, call(HttpMethod.DELETE, "/users/me", viewer).first)
    }
}
