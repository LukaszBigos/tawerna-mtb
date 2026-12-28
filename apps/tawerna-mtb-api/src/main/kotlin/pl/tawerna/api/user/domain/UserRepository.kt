package pl.tawerna.api.user.domain

interface UserRepository {
    fun findByEmail(email: String): User?
    fun save(user: User): User
}
