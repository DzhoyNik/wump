package wump.infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import wump.domain.entity.UserEntity

internal interface UserJpaRepository : JpaRepository<UserEntity, Long> {
    fun findByUsername(username: String): UserEntity?
}
