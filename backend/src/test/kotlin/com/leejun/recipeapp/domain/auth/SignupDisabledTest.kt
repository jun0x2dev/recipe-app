package com.leejun.recipeapp.domain.auth

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@SpringBootTest(properties = ["auth.signup-enabled=false"])
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SignupDisabledTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `signup is rejected when disabled`() {
        mockMvc.post("/api/v1/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"a@example.com","password":"Demo1234!pw","nickname":"tester"}"""
        }.andExpect {
            status { isForbidden() }
            jsonPath("$.error.code") { value("SIGNUP_DISABLED") }
        }
    }
}
