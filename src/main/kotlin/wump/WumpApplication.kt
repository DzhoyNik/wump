package wump

import kotlin.system.exitProcess
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication

@SpringBootApplication(proxyBeanMethods = false)
internal class WumpApplication

@Suppress("SpreadOperator")
fun main(args: Array<String>) {
    val application = SpringApplication(WumpApplication::class.java)
    application.setAddCommandLineProperties(false)
    val context = application.run(*args)
    exitProcess(SpringApplication.exit(context))
}
