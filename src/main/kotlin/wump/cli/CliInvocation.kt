package wump.cli

import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.required

internal const val USAGE = 1
internal const val DATABASE_CONNECTION_ERROR = 9
internal const val SQL_ERROR = 10

internal sealed interface CliInvocation {
    class AccessRequest(
        val login: String,
        val password: String,
        val action: String,
        val resource: String,
        val volume: String,
    ) : CliInvocation

    data object InitializeDatabase : CliInvocation
}

internal fun parseInvocation(args: Array<out String>): CliInvocation? {
    if (args.singleOrNull() == "--init-db") return CliInvocation.InitializeDatabase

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

    return try {
        parser.parse(args)
        CliInvocation.AccessRequest(login, password, action, resource, volume)
    } catch (_: UsagePrinted) {
        null
    }
}

// kotlinx-cli 0.3.6 exposes the help and parser-error handler only internally.
@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
private fun configureUsageExit(parser: ArgParser) {
    parser.outputAndTerminate = { _, _ ->
        print(parser.makeUsage())
        throw UsagePrinted()
    }
}

private class UsagePrinted : RuntimeException(null, null, false, false)
