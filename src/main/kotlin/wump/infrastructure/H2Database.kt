package wump.infrastructure

import java.io.File
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path
import java.nio.file.Paths
import java.sql.SQLException
import javax.sql.DataSource
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy
import org.springframework.boot.system.ApplicationHome
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.jdbc.datasource.DriverManagerDataSource

internal class DatabaseConnectionFailure(
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

@Configuration(proxyBeanMethods = false)
internal class H2Database {
    @Bean
    fun dataSource(environment: Environment): DataSource {
        val configuredPath = environment.getProperty("WUMP_DB_PATH")?.takeIf(String::isNotEmpty)
        val path = try {
            configuredPath?.let { Paths.get(it) } ?: defaultPath()
        } catch (failure: InvalidPathException) {
            throw DatabaseConnectionFailure("The H2 database path is invalid", failure)
        }
        val file = path.toAbsolutePath().normalize().toString().replace(File.separatorChar, '/')
        if (';' in file) throw DatabaseConnectionFailure("The database path contains a JDBC option separator")
        return DriverManagerDataSource("jdbc:h2:file:$file;TRACE_LEVEL_FILE=0", "sa", "")
    }

    @Bean
    fun migrateDatabase(dataSource: DataSource): FlywayMigrationStrategy = FlywayMigrationStrategy { flyway ->
        try {
            dataSource.connection.close()
        } catch (failure: SQLException) {
            throw DatabaseConnectionFailure("Could not open the H2 database", failure)
        }
        flyway.migrate()
    }

    private fun defaultPath(): Path {
        val jar = ApplicationHome(H2Database::class.java).source?.takeIf(File::isFile)
        val jarDir = jar?.parentFile?.toPath()
        val relativePath = Paths.get("data", "wump")
        val projectDir = jarDir?.parent?.takeIf {
            jarDir.fileName.toString() == "target" && Files.isRegularFile(it.resolve("pom.xml"))
        }
        return (projectDir ?: jarDir)?.resolve(relativePath) ?: relativePath
    }
}
