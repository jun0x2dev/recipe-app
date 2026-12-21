package com.leejun.recipeapp.domain.admin

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.global.security.JwtProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminApiTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var jwtProvider: JwtProvider

    @Test
    fun `only admins see stats and a suspended user cannot refresh`() {
        val signup = mockMvc.post("/api/v1/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"bad@example.com","password":"Demo1234!pw","nickname":"bad"}"""
        }.andReturn().response.contentAsString
        val refresh = Regex("\"refreshToken\":\"([^\"]+)\"").find(signup)!!.groupValues[1]
        val user = userRepository.findByEmail("bad@example.com").get()
        val admin = userRepository.save(User.create("admin@example.com", "pw", "admin"))
        val userToken = "Bearer " + jwtProvider.generateAccessToken(user.id, user.email, "USER")
        val adminToken = "Bearer " + jwtProvider.generateAccessToken(admin.id, admin.email, "ADMIN")

        mockMvc.get("/api/v1/users/me") { header("Authorization", userToken) }.andExpect { status { isOk() } }
        mockMvc.get("/api/v1/admin/stats") { header("Authorization", userToken) }.andExpect { status { isForbidden() } }
        mockMvc.get("/api/v1/admin/stats") { header("Authorization", adminToken) }.andExpect {
            status { isOk() }
            jsonPath("$.data.activeNow") { value(2) }
        }
        fun addMenu(token: String, body: String) = mockMvc.post("/api/v1/admin/menus") {
            header("Authorization", token)
            contentType = MediaType.APPLICATION_JSON
            content = body
        }.andReturn().response.status
        val menu = """{"name":"마라샹궈","cuisine":"CHINESE","mainWay":"ORDER","dinner":true}"""
        assertEquals(403, addMenu(userToken, menu))
        assertEquals(400, addMenu(adminToken, """{"name":"무시간","cuisine":"KOREAN","mainWay":"COOK"}"""))
        assertEquals(201, addMenu(adminToken, menu))
        assertEquals(409, addMenu(adminToken, menu))

        mockMvc.post("/api/v1/admin/users/${user.id}/suspend") { header("Authorization", adminToken) }
            .andExpect { status { isOk() } }
        mockMvc.post("/api/v1/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$refresh"}"""
        }.andExpect { status { is4xxClientError() } }
    }
}
