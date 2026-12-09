package wump.infrastructure

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

internal object H2Database {
    fun open(): Connection {
        val configuredPath = System.getenv("WUMP_DB_PATH")?.takeIf(String::isNotEmpty)
        val path = configuredPath?.let { Paths.get(it) } ?: defaultPath()
        val file = path.toAbsolutePath().normalize().toString().replace(File.separatorChar, '/')
        if (';' in file) throw SQLException("The database path contains a JDBC option separator.")
        return DriverManager.getConnection("jdbc:h2:file:$file;IFEXISTS=TRUE;TRACE_LEVEL_FILE=0", "sa", "")
    }

    private fun defaultPath(): Path {
        val codePath = Paths.get(H2Database::class.java.protectionDomain.codeSource.location.toURI())
        val relativePath = Paths.get("data", "wump")
        return if (Files.isRegularFile(codePath)) codePath.resolveSibling(relativePath) else relativePath
    }
}
