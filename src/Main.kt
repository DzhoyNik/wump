import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.required
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val parser = ArgParser("java -jar app.jar")
    val login by parser.option(ArgType.String, "login", description = "User login").required()
    val password by parser.option(ArgType.String, "password", description = "User password").required()
    val action by parser.option(ArgType.String, "action", description = "Action: read, write or execute").required()
    val resource by parser.option(ArgType.String, "resource", description = "Dot-separated resource path").required()
    val volume by parser.option(ArgType.String, "volume", description = "Requested volume (non-negative integer)").required()

    configureUsageExit(parser)
    parser.parse(args)
    exitProcess(AccessControl.check(login, password, action, resource, volume).code)
}

// kotlinx-cli 0.3.6 keeps its help and parser-error exit handler internal.
@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
private fun configureUsageExit(parser: ArgParser) {
    parser.outputAndTerminate = { _, _ ->
        print(parser.makeUsage())
        exitProcess(Status.USAGE.code)
    }
}
