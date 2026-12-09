import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.SpringApplication
import wump.WumpApplication
import wump.cli.CliInvocation
import wump.domain.Action
import wump.domain.entity.PermissionEntity
import wump.domain.entity.ResourceEntity
import wump.domain.entity.UserEntity
import wump.infrastructure.persistence.PermissionJpaRepository
import wump.infrastructure.persistence.ResourceJpaRepository
import wump.infrastructure.persistence.UserJpaRepository

class JpaStorageTest {
    @Test
    fun savesAndFindsEntitiesWithGeneratedIds(@TempDir directory: Path) {
        val application = SpringApplication(WumpApplication::class.java)
        application.addInitializers({ context ->
            context.beanFactory.registerSingleton("cliInvocation", CliInvocation.InitializeDatabase)
        })

        application.run(
            "--WUMP_DB_PATH=${directory.resolve("access")}",
            "--logging.config=classpath:logback-jpa-test.xml",
        ).use { context ->
            val users = context.getBean(UserJpaRepository::class.java)
            val resources = context.getBean(ResourceJpaRepository::class.java)
            val permissions = context.getBean(PermissionJpaRepository::class.java)

            val user = users.saveAndFlush(UserEntity("tester", ByteArray(16), ByteArray(32)))
            val parent = resources.saveAndFlush(ResourceEntity("Test", volumeLimit = 12))
            val child = resources.saveAndFlush(ResourceEntity("Test.Child", volumeLimit = 8, parent = parent))
            val permission = permissions.saveAndFlush(PermissionEntity(user, child, Action.READ))

            assertNotNull(user.id)
            assertNotNull(parent.id)
            assertNotNull(child.id)
            assertNotNull(permission.id)
            assertEquals(user.id, users.findByUsername("tester")?.id)
            assertTrue(resources.existsByResourcePath("Test.Child"))
            assertEquals(parent.id, resources.findByResourcePath("Test.Child")?.parent?.id)
            val grants = permissions.findAllByUserUsernameAndAction("tester", Action.READ)
            assertEquals(listOf("Test.Child"), grants.map { it.resource.resourcePath })
        }
    }
}
