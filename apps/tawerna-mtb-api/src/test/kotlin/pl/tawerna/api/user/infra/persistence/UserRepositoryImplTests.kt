package pl.tawerna.api.user.infra.persistence

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import pl.tawerna.api.user.domain.User
import pl.tawerna.api.user.domain.UserRole
import java.time.Instant

class UserRepositoryImplTests {
    private val jpaUserRepository = Mockito.mock(JpaUserRepository::class.java)
    private val userRepository = UserRepositoryImpl(jpaUserRepository)

    @Test
    fun `findByEmail trims and lowercases email before searching`() {
        val entity = UserEntity(
            id = 42,
            email = "rider@example.com",
            passwordHash = "hashed-password",
            role = UserRole.USER,
            createdAt = Instant.parse("2026-01-15T10:00:00Z")
        )
        Mockito.`when`(jpaUserRepository.findByEmailIgnoreCase("rider@example.com"))
            .thenReturn(entity)

        val actual = userRepository.findByEmail("  Rider@Example.COM  ")

        assertEquals(
            User(
                id = 42,
                email = "rider@example.com",
                passwordHash = "hashed-password",
                role = UserRole.USER,
                createdAt = Instant.parse("2026-01-15T10:00:00Z")
            ),
            actual
        )
        Mockito.verify(jpaUserRepository).findByEmailIgnoreCase("rider@example.com")
    }

    @Test
    fun `findByEmail returns null when no account exists`() {
        Mockito.`when`(jpaUserRepository.findByEmailIgnoreCase("missing@example.com"))
            .thenReturn(null)

        assertNull(userRepository.findByEmail("Missing@Example.com"))
    }

    @Test
    fun `save trims and lowercases email and maps saved entity to domain`() {
        val user = User(
            email = "  Rider@Example.COM ",
            passwordHash = "hashed-password"
        )
        val createdAt = Instant.parse("2026-02-01T12:30:00Z")
        Mockito.`when`(
            jpaUserRepository.save(
                Mockito.any(UserEntity::class.java) ?: UserEntity(
                    email = "rider@example.com",
                    passwordHash = "hashed-password"
                )
            )
        ).thenAnswer { invocation ->
            val savedEntity = invocation.getArgument<UserEntity>(0)
            UserEntity(
                id = 9,
                email = savedEntity.email,
                passwordHash = savedEntity.passwordHash,
                role = savedEntity.role,
                createdAt = createdAt
            )
        }

        val actual = userRepository.save(user)

        assertEquals(
            User(
                id = 9,
                email = "rider@example.com",
                passwordHash = "hashed-password",
                role = UserRole.USER,
                createdAt = createdAt
            ),
            actual
        )
        val savedEntity = ArgumentCaptor.forClass(UserEntity::class.java)
        Mockito.verify(jpaUserRepository).save(savedEntity.capture())
        assertEquals("rider@example.com", savedEntity.value.email)
    }
}
