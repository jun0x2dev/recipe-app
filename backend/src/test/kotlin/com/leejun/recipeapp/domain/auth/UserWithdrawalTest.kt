package com.leejun.recipeapp.domain.auth

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.junit.jupiter.api.Assertions.assertEquals

/**
 * - 계정 삭제를 실제 DB와 보안 필터까지 거쳐 검증한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserWithdrawalTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private fun call(method: HttpMethod, path: String, token: String? = null, body: Any? = null): Pair<Int, JsonNode?> {
        val builder = request(method, "/api/v1$path")
        token?.let { builder.header("Authorization", "Bearer $it") }
        body?.let { builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(it)) }
        val response = mockMvc.perform(builder).andReturn().response
        val json = response.contentAsString.takeIf { it.isNotBlank() }?.let { objectMapper.readTree(it) }
        return response.status to json?.get("data")
    }

    private fun signUp(email: String): JsonNode =
        call(HttpMethod.POST, "/auth/signup", body = mapOf("email" to email, "password" to PASSWORD, "nickname" to "tester")).second!!

    private fun recipe() = mapOf(
        "title" to "김치볶음밥",
        "visibility" to "PUBLIC",
        "ingredients" to listOf(mapOf("name" to "밥")),
        "steps" to listOf(mapOf("description" to "볶는다"))
    )

    @Test
    fun `withdraw removes user data and blocks further use`() {
        val leaving = signUp("leaving@example.com")
        val staying = signUp("staying@example.com")
        val token = leaving["accessToken"].asText()
        val otherToken = staying["accessToken"].asText()

        val mine = call(HttpMethod.POST, "/recipes", token, recipe()).second!!["id"].asLong()
        val theirs = call(HttpMethod.POST, "/recipes", otherToken, recipe()).second!!["id"].asLong()
        call(HttpMethod.POST, "/recipes/$theirs/like", token)
        call(HttpMethod.POST, "/recipes/$mine/like", otherToken)

        assertEquals(204, call(HttpMethod.DELETE, "/users/me", token).first)

        assertEquals(404, call(HttpMethod.GET, "/recipes/$mine", otherToken).first)
        assertEquals(0, call(HttpMethod.GET, "/recipes/$theirs", otherToken).second!!["likeCount"].asInt())
        assertEquals(0, call(HttpMethod.GET, "/recipes/liked", otherToken).second!!["content"].size())
        val credentials = mapOf("email" to "leaving@example.com", "password" to PASSWORD)
        assertEquals(401, call(HttpMethod.POST, "/auth/login", body = credentials).first)
        val refresh = mapOf("refreshToken" to leaving["refreshToken"].asText())
        assertEquals(401, call(HttpMethod.POST, "/auth/refresh", body = refresh).first)
        // 만료 전 access token으로는 새 데이터를 만들 수 없다.
        assertEquals(404, call(HttpMethod.POST, "/recipes", token, recipe()).first)
        assertEquals(404, call(HttpMethod.DELETE, "/users/me", token).first)
        signUp("leaving@example.com")
    }

    private companion object {
        const val PASSWORD = "Demo1234!pw"
    }
}
