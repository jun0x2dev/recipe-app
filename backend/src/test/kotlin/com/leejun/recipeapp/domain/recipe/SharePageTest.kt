package com.leejun.recipeapp.domain.recipe

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SharePageTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var recipeRepository: RecipeRepository
    @Autowired lateinit var userRepository: UserRepository

    @Test
    fun `only public recipes are shown without login and titles are escaped`() {
        val user = userRepository.save(User.create("share@example.com", "pw", "share"))
        fun save(title: String, visibility: RecipeVisibility) =
            recipeRepository.save(Recipe.create(user, title, null, null, null, visibility)).id
        val open = save("<script>x</script>", RecipeVisibility.PUBLIC)
        val hidden = save("비밀 레시피", RecipeVisibility.PRIVATE)

        mockMvc.get("/r/$open").andExpect {
            status { isOk() }
            content { string(containsString("&lt;script&gt;x")) }
            content { string(not(containsString("<script>x"))) }
        }
        mockMvc.get("/r/$hidden").andExpect {
            status { isNotFound() }
            content { string(not(containsString("비밀"))) }
        }
        mockMvc.get("/.well-known/apple-app-site-association").andExpect { status { isOk() } }
    }
}
