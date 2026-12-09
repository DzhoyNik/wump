package wump.cli

import jakarta.persistence.PersistenceException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.CommandLineRunner
import org.springframework.boot.ExitCodeGenerator
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Component
import wump.application.AccessControl
import wump.application.AccessDecision

@Component
internal class AccessCommand @Autowired constructor(
    private val invocation: CliInvocation,
    private val accessControl: AccessControl,
) : CommandLineRunner, ExitCodeGenerator {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var status = 0

    override fun run(vararg args: String) {
        status = when (invocation) {
            CliInvocation.InitializeDatabase -> 0
            is CliInvocation.AccessRequest -> checkAccess(invocation)
        }
        logger.info("CLI exit code: {}", status)
    }

    override fun getExitCode(): Int = status

    private fun checkAccess(request: CliInvocation.AccessRequest): Int = try {
        accessControl.check(
            request.login, request.password, request.action, request.resource, request.volume,
        ).exitCode()
    } catch (failure: DataAccessException) {
        logger.error("Access query failed", failure)
        SQL_ERROR
    } catch (failure: PersistenceException) {
        logger.error("Access query failed", failure)
        SQL_ERROR
    }
}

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
