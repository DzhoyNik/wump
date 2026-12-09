package wump.cli

import java.nio.file.InvalidPathException
import java.sql.Connection
import java.sql.SQLException
import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.required
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.BeanCreationException
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.CommandLineRunner
import org.springframework.boot.ExitCodeGenerator
import org.springframework.stereotype.Component
import wump.application.AccessControl
import wump.application.AccessDecision

private const val USAGE = 1
private const val DATABASE_CONNECTION_ERROR = 9
private const val SQL_ERROR = 10

@Component
internal class AccessCommand @Autowired constructor(
    private val connections: ObjectProvider<Connection>,
    private val accessControl: AccessControl,
) : CommandLineRunner, ExitCodeGenerator {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var status = 0

    override fun run(vararg args: String) {
        status = execute(args)
        logger.info("CLI exit code: {}", status)
    }

    override fun getExitCode(): Int = status

    private fun execute(args: Array<out String>): Int {
        val parser = ArgParser("java -jar app.jar")
        val login by parser.option(ArgType.String, "login", description = "User login").required()
        val password by parser.option(ArgType.String, "password", description = "User password").required()
        val action by parser.option(ArgType.String, "action", description = "Action: read, write or execute").required()
        val resource by parser.option(
            ArgType.String, "resource", description = "Dot-separated resource path",
        ).required()
        val volume by parser.option(
            ArgType.String, "volume", description = "Requested volume (non-negative integer)",
        ).required()
        configureUsageExit(parser)

        try {
            parser.parse(args)
        } catch (_: UsagePrinted) {
            return USAGE
        }
        return checkAccess(login, password, action, resource, volume)
    }

    // kotlinx-cli 0.3.6 exposes the help and parser-error handler only internally.
    @Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
    private fun configureUsageExit(parser: ArgParser) {
        parser.outputAndTerminate = { _, _ ->
            print(parser.makeUsage())
            throw UsagePrinted()
        }
    }

    private fun checkAccess(login: String, password: String, action: String, resource: String, volume: String): Int {
        val connection = try {
            connections.getObject()
        } catch (failure: BeanCreationException) {
            if (!failure.contains(SQLException::class.java) && !failure.contains(InvalidPathException::class.java)) {
                throw failure
            }
            return DATABASE_CONNECTION_ERROR
        }

        return try {
            connection.use {
                accessControl.check(login, password, action, resource, volume).exitCode()
            }
        } catch (_: SQLException) {
            SQL_ERROR
        }
    }
}

private class UsagePrinted : RuntimeException(null, null, false, false)

// The numeric exit codes are part of the CLI contract.
@Suppress("MagicNumber")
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
