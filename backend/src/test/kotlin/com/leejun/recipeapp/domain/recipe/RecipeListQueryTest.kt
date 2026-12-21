package com.leejun.recipeapp.domain.recipe

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import jakarta.persistence.EntityManagerFactory
import org.hibernate.SessionFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest(properties = ["spring.jpa.properties.hibernate.generate_statistics=true"])
@ActiveProfiles("test")
class RecipeListQueryTest {

    @Autowired lateinit var recipeService: RecipeService
    @Autowired lateinit var recipeRepository: RecipeRepository
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var entityManagerFactory: EntityManagerFactory

    @Test
    fun `liked flags are loaded without a query per recipe`() {
        val user = userRepository.save(User.create("list@example.com", "pw", "list"))
        val recipes = (1..10).map {
            recipeRepository.save(Recipe.create(user, "목록 $it", null, null, null, RecipeVisibility.PUBLIC))
        }
        recipeService.toggleLike(user.id, recipes[3].id)
        val statistics = entityManagerFactory.unwrap(SessionFactory::class.java).statistics
        statistics.clear()

        val page = recipeService.getPublicRecipes(user.id, "목록", PageRequest.of(0, 20))

        assertEquals(listOf(recipes[3].id), page.content.filter { it.liked }.map { it.id })
        assertTrue(statistics.prepareStatementCount <= 3, "queries: ${statistics.prepareStatementCount}")
    }

    @Test
    fun `liked list hides recipes that became private but keeps my own`() {
        val author = userRepository.save(User.create("author@example.com", "pw", "author"))
        val fan = userRepository.save(User.create("fan@example.com", "pw", "fan"))
        val theirs = recipeRepository.save(Recipe.create(author, "남의 것", null, null, null, RecipeVisibility.PUBLIC))
        val mine = recipeRepository.save(Recipe.create(fan, "내 것", null, null, null, RecipeVisibility.PRIVATE))
        recipeService.toggleLike(fan.id, theirs.id)
        recipeService.toggleLike(fan.id, mine.id)
        theirs.update("남의 것", null, null, null, RecipeVisibility.PRIVATE)
        recipeRepository.save(theirs)

        val liked = recipeService.getLikedRecipes(fan.id, PageRequest.of(0, 20))

        assertEquals(listOf(mine.id), liked.content.map { it.id })
    }
}
