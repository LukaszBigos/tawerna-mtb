package pl.tawerna.api.user.domain

import java.time.Instant

data class User(
    val id: Long? = null,
    val email: String,
    val passwordHash: String,
    val role: UserRole = UserRole.USER,
    val createdAt: Instant = Instant.now()
)
