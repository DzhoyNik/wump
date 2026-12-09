package wump

import jakarta.persistence.PersistenceException
import kotlin.system.exitProcess
import org.flywaydb.core.api.FlywayException
import org.slf4j.LoggerFactory
import org.springframework.beans.BeansException
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.dao.DataAccessException
import wump.cli.DATABASE_CONNECTION_ERROR
import wump.cli.SQL_ERROR
import wump.cli.USAGE
import wump.cli.parseInvocation
import wump.infrastructure.DatabaseConnectionFailure

@SpringBootApplication(proxyBeanMethods = false)
internal class WumpApplication

fun main(args: Array<String>) {
    val invocation = parseInvocation(args) ?: exitProcess(USAGE)
    val application = SpringApplication(WumpApplication::class.java)
    application.addInitializers({ context ->
        context.beanFactory.registerSingleton("cliInvocation", invocation)
    })
    val context = try {
        application.run()
    } catch (failure: BeansException) {
        val status = startupExitCode(failure) ?: throw failure
        LoggerFactory.getLogger(WumpApplication::class.java).info("CLI exit code: {}", status)
        exitProcess(status)
    }
    exitProcess(SpringApplication.exit(context))
}

private fun startupExitCode(failure: BeansException): Int? {
    val causes = generateSequence<Throwable>(failure) { it.cause }.toList()
    return when {
        causes.any { it is DatabaseConnectionFailure } -> DATABASE_CONNECTION_ERROR
        causes.any { it is FlywayException || it is PersistenceException || it is DataAccessException } -> SQL_ERROR
        else -> null
    }
}
