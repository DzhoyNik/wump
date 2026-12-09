package wump.infrastructure.persistence

import org.springframework.stereotype.Repository
import wump.application.AccountRepository
import wump.application.PasswordHash
import wump.application.ResourceCatalog
import wump.domain.Action
import wump.domain.ResourcePath

@Repository
internal class JpaAccessData(
    private val users: UserJpaRepository,
    private val resources: ResourceJpaRepository,
    private val permissions: PermissionJpaRepository,
) : AccountRepository, ResourceCatalog {
    override fun findPasswordHash(login: String): PasswordHash? =
        users.findByUsername(login)?.let { PasswordHash(it.passwordSalt, it.passwordHash) }

    override fun findGrantedPaths(login: String, action: Action): List<String> =
        permissions.findAllByUserUsernameAndAction(login, action).map { it.resource.resourcePath }

    override fun findVolumeLimit(path: ResourcePath): Int? =
        resources.findByResourcePath(path.value)?.volumeLimit
}
