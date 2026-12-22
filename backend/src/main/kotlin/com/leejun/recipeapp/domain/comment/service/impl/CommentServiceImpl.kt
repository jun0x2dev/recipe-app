package com.leejun.recipeapp.domain.comment.service.impl

import com.leejun.recipeapp.domain.auth.repository.UserRepository
import com.leejun.recipeapp.domain.comment.dto.*
import com.leejun.recipeapp.domain.comment.entity.CommentReport
import com.leejun.recipeapp.domain.comment.entity.CommentType
import com.leejun.recipeapp.domain.comment.entity.RecipeComment
import com.leejun.recipeapp.domain.comment.repository.CommentReportRepository
import com.leejun.recipeapp.domain.comment.repository.RecipeCommentRepository
import com.leejun.recipeapp.domain.comment.service.CommentService
import com.leejun.recipeapp.domain.moderation.entity.ReportReason
import com.leejun.recipeapp.domain.recipe.entity.Recipe
import com.leejun.recipeapp.domain.recipe.entity.RecipeVisibility
import com.leejun.recipeapp.domain.recipe.service.RecipeService
import com.leejun.recipeapp.global.exception.CustomException
import com.leejun.recipeapp.global.exception.ErrorCode
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class CommentServiceImpl(
    private val commentRepository: RecipeCommentRepository,
    private val reportRepository: CommentReportRepository,
    private val recipeService: RecipeService,
    private val userRepository: UserRepository
) : CommentService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getComments(userId: Long, recipeId: Long, pageable: Pageable): CommentListResponse {
        publicRecipe(userId, recipeId)
        val summary = commentRepository.summarize(listOf(recipeId)).firstOrNull()
        return CommentListResponse(
            summary?.average,
            summary?.count ?: 0,
            commentRepository.findByRecipeIdAndUserIdAndType(recipeId, userId, CommentType.REVIEW)
                ?.let { CommentResponse.from(it, userId) },
            commentRepository.findVisible(userId, recipeId, pageable).map { CommentResponse.from(it, userId) }
        )
    }

    @Transactional
    override fun create(userId: Long, recipeId: Long, request: CommentRequest) {
        val recipe = publicRecipe(userId, recipeId)
        val type = request.type!!
        if (type == CommentType.REVIEW) {
            if (recipe.user.id == userId) throw CustomException(ErrorCode.CANNOT_REVIEW_OWN_RECIPE)
            if (commentRepository.findByRecipeIdAndUserIdAndType(recipeId, userId, type) != null) {
                throw CustomException(ErrorCode.REVIEW_ALREADY_EXISTS)
            }
        }
        val user = userRepository.findByIdAndDeletedAtIsNull(userId) ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
        commentRepository.save(RecipeComment.create(recipe, user, type, rating(type, request), request.content.trim()))
    }

    @Transactional
    override fun update(userId: Long, commentId: Long, request: CommentRequest) {
        val comment = ownComment(userId, commentId)
        publicRecipe(userId, comment.recipe.id)
        comment.edit(rating(comment.type, request), request.content.trim())
    }

    @Transactional
    override fun delete(userId: Long, commentId: Long) = remove(ownComment(userId, commentId))

    @Transactional
    override fun report(userId: Long, commentId: Long, reason: ReportReason) {
        val comment = find(commentId)
        publicRecipe(userId, comment.recipe.id)
        if (comment.user.id == userId) throw CustomException(ErrorCode.CANNOT_REPORT_OWN_COMMENT)
        if (reportRepository.existsByReporterIdAndCommentId(userId, commentId)) {
            throw CustomException(ErrorCode.REPORT_ALREADY_EXISTS)
        }
        val reporter = userRepository.findByIdAndDeletedAtIsNull(userId) ?: throw CustomException(ErrorCode.USER_NOT_FOUND)
        reportRepository.save(CommentReport.create(reporter, comment, reason))
        log.info("Comment reported: commentId={}, reason={}", commentId, reason)
    }

    override fun getPendingReports(pageable: Pageable): Page<CommentReportResponse> =
        reportRepository.findPending(pageable).map { CommentReportResponse.from(it) }

    @Transactional
    override fun dismissReport(reportId: Long) = reportRepository.deleteById(reportId)

    @Transactional
    override fun takeDown(commentId: Long) {
        remove(find(commentId))
        log.info("Comment taken down by admin: commentId={}", commentId)
    }

    @Transactional
    override fun purgeUser(userId: Long) {
        reportRepository.deleteAllRelatedToUser(userId)
        commentRepository.deleteAllRelatedToUser(userId)
    }

    private fun remove(comment: RecipeComment) {
        reportRepository.deleteAllByCommentId(comment.id)
        commentRepository.delete(comment)
    }

    private fun rating(type: CommentType, request: CommentRequest): Int? =
        if (type != CommentType.REVIEW) null else request.rating ?: throw CustomException(ErrorCode.RATING_REQUIRED)

    private fun find(commentId: Long): RecipeComment =
        commentRepository.findById(commentId).orElseThrow { CustomException(ErrorCode.COMMENT_NOT_FOUND) }

    // 남의 글은 있는지도 알려 주지 않는다.
    private fun ownComment(userId: Long, commentId: Long): RecipeComment =
        find(commentId).takeIf { it.user.id == userId } ?: throw CustomException(ErrorCode.COMMENT_NOT_FOUND)

    private fun publicRecipe(userId: Long, recipeId: Long): Recipe =
        recipeService.findAccessible(userId, recipeId).also {
            if (it.visibility != RecipeVisibility.PUBLIC) throw CustomException(ErrorCode.RECIPE_ACCESS_DENIED)
        }
}
