package pl.tawerna.api.user.infra.persistence

import org.springframework.stereotype.Repository
import pl.tawerna.api.user.domain.User
import pl.tawerna.api.user.domain.UserRepository
import java.util.Locale

@Repository
class UserRepositoryImpl(
    private val jpaUserRepository: JpaUserRepository
) : UserRepository {
    override fun findByEmail(email: String): User? {
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        return jpaUserRepository.findByEmailIgnoreCase(normalizedEmail)?.toDomain()
    }

    override fun save(user: User): User {
        val normalizedUser = user.copy(email = user.email.trim().lowercase(Locale.ROOT))
        return jpaUserRepository.save(normalizedUser.toEntity()).toDomain()
    }
}

private fun UserEntity.toDomain(): User = User(
    id = id,
    email = email,
    passwordHash = passwordHash,
    role = role,
    createdAt = createdAt
)

private fun User.toEntity(): UserEntity = UserEntity(
    id = id,
    email = email,
    passwordHash = passwordHash,
    role = role,
    createdAt = createdAt
)
