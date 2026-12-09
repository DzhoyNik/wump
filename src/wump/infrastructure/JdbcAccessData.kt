package wump.infrastructure

import java.sql.Connection
import wump.application.AccountRepository
import wump.application.PasswordHash
import wump.application.ResourceCatalog
import wump.domain.Action
import wump.domain.ResourcePath

internal class JdbcAccessData(private val connection: Connection) : AccountRepository, ResourceCatalog {
    override fun findPasswordHash(login: String): PasswordHash? = connection.prepareStatement(
        "SELECT password_salt, password_hash FROM app_users WHERE login = ?",
    ).use { statement ->
        statement.setString(1, login)
        statement.executeQuery().use { rows ->
            if (rows.next()) PasswordHash(rows.getBytes("password_salt"), rows.getBytes("password_hash")) else null
        }
    }

    override fun findVolumeLimit(path: ResourcePath): Int? = connection.prepareStatement(
        "SELECT volume_limit FROM resources WHERE resource_path = ?",
    ).use { statement ->
        statement.setString(1, path.value)
        statement.executeQuery().use { rows ->
            if (rows.next()) rows.getInt("volume_limit") else null
        }
    }

    override fun findGrantedPaths(login: String, action: Action): List<String> = connection.prepareStatement(
        "SELECT resource_path FROM resource_grants WHERE login = ? AND action_name = ?",
    ).use { statement ->
        statement.setString(1, login)
        statement.setString(2, action.flagValue)
        statement.executeQuery().use { rows ->
            buildList {
                while (rows.next()) add(rows.getString("resource_path"))
            }
        }
    }
}
