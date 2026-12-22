package com.leejun.recipeapp.domain.comment

import com.leejun.recipeapp.domain.auth.entity.User
import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.auth.service.UserService
import com.leejun.recipeapp.domain.comment.dto.CommentRequest
import com.leejun.recipeapp.domain.comment.entity.CommentType
import com.leejun.recipeapp.domain.comment.repository.CommentReportRepository
import com.leejun.recipeapp.domain.comment.repository.RecipeCommentRepository
import com.leejun.recipeapp.domain.comment.service.CommentService
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import com.leejun.recipeapp.domain.moderation.service.ModerationService
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.repository.RecipeRepository
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class CommentTest {

    @Autowired lateinit var commentService: CommentService
    @Autowired lateinit var recipeService: RecipeService
    @Autowired lateinit var moderationService: ModerationService
    @Autowired lateinit var userService: UserService
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var recipeRepository: RecipeRepository
    @Autowired lateinit var commentRepository: RecipeCommentRepository
    @Autowired lateinit var reportRepository: CommentReportRepository

    private val page = PageRequest.of(0, 20)

    private fun user(name: String) = userRepository.save(User.create("$name@comment.test", "pw", name))
    private fun recipe(owner: User, visibility: RecipeVisibility = RecipeVisibility.PUBLIC) =
        recipeRepository.save(Recipe.create(owner, "후기 대상", null, null, null, visibility))
    private fun review(rating: Int?) = CommentRequest(CommentType.REVIEW, rating, "맛있어요")
    private fun fails(code: ErrorCode, block: () -> Unit) =
        assertEquals(code, assertThrows(CustomException::class.java) { block() }.errorCode)

    @Test
    fun `one review per person, none on my own or private recipes, average follows`() {
        val author = user("author1")
        val fan = user("fan1")
        val other = user("other1")
        val open = recipe(author)

        commentService.create(fan.id, open.id, review(5))
        commentService.create(other.id, open.id, review(2))
        fails(ErrorCode.REVIEW_ALREADY_EXISTS) { commentService.create(fan.id, open.id, review(1)) }
        fails(ErrorCode.CANNOT_REVIEW_OWN_RECIPE) { commentService.create(author.id, open.id, review(5)) }
        fails(ErrorCode.RATING_REQUIRED) { commentService.create(author.id.let { user("norate").id }, open.id, review(null)) }
        fails(ErrorCode.RECIPE_ACCESS_DENIED) {
            commentService.create(fan.id, recipe(author, RecipeVisibility.PRIVATE).id, review(3))
        }
        fails(ErrorCode.RECIPE_ACCESS_DENIED) { recipeService.toggleLike(fan.id, recipe(author, RecipeVisibility.PRIVATE).id) }
        assertEquals(3.5, commentService.getComments(fan.id, open.id, page).averageRating)

        moderationService.blockUser(fan.id, other.id)
        assertEquals(1, commentService.getComments(fan.id, open.id, page).comments.totalElements)
    }

    @Test
    fun `withdrawal removes comments and reports on both sides`() {
        val leaving = user("leaving")
        val stays = user("stays")
        val theirs = recipe(leaving)
        val others = recipe(stays)
        commentService.create(stays.id, theirs.id, review(4))
        commentService.create(leaving.id, others.id, review(4))
        val onTheirs = commentRepository.findByRecipeIdAndUserIdAndType(theirs.id, stays.id, CommentType.REVIEW)!!
        val byThem = commentRepository.findByRecipeIdAndUserIdAndType(others.id, leaving.id, CommentType.REVIEW)!!
        commentService.report(leaving.id, onTheirs.id, ReportReason.SPAM)
        commentService.report(stays.id, byThem.id, ReportReason.SPAM)

        userService.withdraw(leaving.id)

        assertEquals(false, commentRepository.existsById(onTheirs.id))
        assertEquals(false, commentRepository.existsById(byThem.id))
        assertEquals(false, reportRepository.existsByReporterIdAndCommentId(stays.id, byThem.id))
    }
}
