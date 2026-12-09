package wump.cli

import java.nio.file.InvalidPathException
import java.sql.SQLException
import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.required
import kotlin.system.exitProcess
import wump.application.AccessControl
import wump.application.AccessDecision
import wump.infrastructure.H2Database
import wump.infrastructure.JdbcAccessData
import wump.infrastructure.Sha256PasswordVerifier

private const val USAGE = 1
private const val DATABASE_CONNECTION_ERROR = 9
private const val SQL_ERROR = 10

fun main(args: Array<String>) {
    val parser = ArgParser("java -jar app.jar")
    val login by parser.option(ArgType.String, "login", description = "User login").required()
    val password by parser.option(ArgType.String, "password", description = "User password").required()
    val action by parser.option(ArgType.String, "action", description = "Action: read, write or execute").required()
    val resource by parser.option(ArgType.String, "resource", description = "Dot-separated resource path").required()
    val volume by parser.option(ArgType.String, "volume", description = "Requested volume (non-negative integer)").required()

    configureUsageExit(parser)
    parser.parse(args)
    exitProcess(checkAccess(login, password, action, resource, volume))
}

// kotlinx-cli 0.3.6 keeps its help and parser-error exit handler internal.
@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
private fun configureUsageExit(parser: ArgParser) {
    parser.outputAndTerminate = { _, _ ->
        print(parser.makeUsage())
        exitProcess(USAGE)
    }
}

private fun checkAccess(login: String, password: String, action: String, resource: String, volume: String): Int {
    val connection = try {
        H2Database.open()
    } catch (_: SQLException) {
        return DATABASE_CONNECTION_ERROR
    } catch (_: InvalidPathException) {
        return DATABASE_CONNECTION_ERROR
    }

    return try {
        connection.use {
            val data = JdbcAccessData(it)
            val accessControl = AccessControl(data, data, Sha256PasswordVerifier)
            accessControl.check(login, password, action, resource, volume).exitCode()
        }
    } catch (_: SQLException) {
        SQL_ERROR
    }
}

private fun AccessDecision.exitCode(): Int = when (this) {
    AccessDecision.SUCCESS -> 0
    AccessDecision.INVALID_PASSWORD -> 2
    AccessDecision.UNKNOWN_LOGIN -> 3
    AccessDecision.UNKNOWN_ACTION -> 4
    AccessDecision.ACCESS_DENIED -> 5
    AccessDecision.UNKNOWN_RESOURCE -> 6
    AccessDecision.INVALID_RESOURCE_OR_VOLUME -> 7
    AccessDecision.VOLUME_LIMIT_EXCEEDED -> 8
}
