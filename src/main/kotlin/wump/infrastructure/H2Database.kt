package wump.infrastructure

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import org.springframework.boot.system.ApplicationHome
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy

@Configuration(proxyBeanMethods = false)
internal class H2Database {
    // The CLI opens this connection only after parsing arguments and closes it with use.
    @Bean(destroyMethod = "")
    @Lazy
    fun open(): Connection {
        val configuredPath = System.getenv("WUMP_DB_PATH")?.takeIf(String::isNotEmpty)
        val path = configuredPath?.let { Paths.get(it) } ?: defaultPath()
        val file = path.toAbsolutePath().normalize().toString().replace(File.separatorChar, '/')
        if (';' in file) throw SQLException("The database path contains a JDBC option separator.")
        return DriverManager.getConnection("jdbc:h2:file:$file;IFEXISTS=TRUE;TRACE_LEVEL_FILE=0", "sa", "")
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
