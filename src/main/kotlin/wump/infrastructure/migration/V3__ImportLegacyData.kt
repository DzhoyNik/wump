package wump.infrastructure.migration

import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import org.springframework.stereotype.Component

@Component
@Suppress("ClassNaming")
internal class V3__ImportLegacyData : BaseJavaMigration() {
    override fun migrate(context: Context) {
        val connection = context.connection
        val legacyTables = setOf("APP_USERS", "RESOURCES", "RESOURCE_GRANTS")
        val present = connection.metaData.getTables(null, "PUBLIC", "%", null).use { tables ->
            buildSet {
                while (tables.next()) {
                    val table = tables.getString("TABLE_NAME")
                    if (table in legacyTables) add(table)
                }
            }
        }
        if (present.isEmpty()) return
        check(present == legacyTables) { "Incomplete legacy H2 schema in PUBLIC: $present" }

        connection.createStatement().use { sql ->
            sql.executeUpdate(
                """
                INSERT INTO WUMP.app_users (login, password_salt, password_hash)
                SELECT login, password_salt, password_hash FROM PUBLIC.app_users
                """.trimIndent(),
            )
            sql.executeUpdate(
                """
                INSERT INTO WUMP.resources (resource_path, volume_limit)
                SELECT resource_path, volume_limit FROM PUBLIC.resources
                """.trimIndent(),
            )
            sql.executeUpdate(
                """
                UPDATE WUMP.resources AS child
                SET parent_id = (
                    SELECT parent.id FROM PUBLIC.resources AS original
                    JOIN WUMP.resources AS parent ON parent.resource_path = original.parent_path
                    WHERE original.resource_path = child.resource_path
                )
                """.trimIndent(),
            )
            sql.executeUpdate(
                """
                INSERT INTO WUMP.resource_grants (user_id, resource_id, action_name)
                SELECT account.id, resource.id, UPPER(grant_row.action_name)
                FROM PUBLIC.resource_grants AS grant_row
                JOIN WUMP.app_users AS account ON account.login = grant_row.login
                JOIN WUMP.resources AS resource ON resource.resource_path = grant_row.resource_path
                """.trimIndent(),
            )
        }
    }
}
