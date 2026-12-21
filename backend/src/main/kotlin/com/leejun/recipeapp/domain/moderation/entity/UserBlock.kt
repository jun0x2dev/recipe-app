package com.leejun.recipeapp.domain.moderation.entity

import com.leejun.recipeapp.domain.auth.entity.User
import jakarta.persistence.*
import java.time.LocalDateTime

/**
 * - blocker가 blocked의 레시피를 보지 않겠다는 설정이다.
 */
@Entity
@Table(
    name = "user_blocks",
    uniqueConstraints = [UniqueConstraint(columnNames = ["blocker_id", "blocked_id"])]
)
class UserBlock private constructor(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blocker_id", nullable = false)
    val blocker: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blocked_id", nullable = false)
    val blocked: User
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()

    companion object {
        fun create(blocker: User, blocked: User): UserBlock = UserBlock(blocker, blocked)
    }
}
