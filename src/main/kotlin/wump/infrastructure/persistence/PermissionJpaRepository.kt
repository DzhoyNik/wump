package wump.infrastructure.persistence

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import wump.domain.Action
import wump.domain.entity.PermissionEntity

internal interface PermissionJpaRepository : JpaRepository<PermissionEntity, Long> {
    @EntityGraph(attributePaths = ["resource"])
    fun findAllByUserUsernameAndAction(username: String, action: Action): List<PermissionEntity>
}
