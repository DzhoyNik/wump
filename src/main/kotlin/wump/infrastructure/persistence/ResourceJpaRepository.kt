package wump.infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import wump.domain.entity.ResourceEntity

internal interface ResourceJpaRepository : JpaRepository<ResourceEntity, Long> {
    fun findByResourcePath(resourcePath: String): ResourceEntity?
    fun existsByResourcePath(resourcePath: String): Boolean
}
