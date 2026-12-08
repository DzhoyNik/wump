import java.security.MessageDigest
import java.util.Base64

internal enum class Status(val code: Int) {
    SUCCESS(0),
    USAGE(1),
    INVALID_PASSWORD(2),
    UNKNOWN_LOGIN(3),
    UNKNOWN_ACTION(4),
    ACCESS_DENIED(5),
    UNKNOWN_RESOURCE(6),
    INVALID_RESOURCE_OR_VOLUME(7),
    VOLUME_LIMIT_EXCEEDED(8),
}

private enum class Action(val flagValue: String) {
    READ("read"),
    WRITE("write"),
    EXECUTE("execute"),
}

private class User(
    salt: String,
    passwordHash: String,
    val grants: Map<String, Set<Action>>,
) {
    private val saltBytes = Base64.getDecoder().decode(salt)
    private val expectedHash = Base64.getDecoder().decode(passwordHash)

    fun matchesPassword(password: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltBytes)
        return MessageDigest.isEqual(expectedHash, digest.digest(password.toByteArray(Charsets.UTF_8)))
    }
}

internal object AccessControl {
    private val resourceName = Regex("[A-Za-z0-9_]{1,20}")

    private val volumeLimits = mapOf(
        "A" to 100,
        "A.B" to 50,
        "A.B.C" to 20,
        "A.B.C.f_d" to 5,
        "A.A8B" to 30,
        "A.A8B.C" to 15,
        "A.A8B.C.f_d" to 5,
        "Tools" to 10,
        "Tools.Run" to 10,
    )

    private val users = mapOf(
        "alice" to User(
            salt = "Tq74PJG0mR0ZA1xt3MYXOw==",
            passwordHash = "1x+LzFPHJsqr7xMI438KR6LwJ68wdL0FvrXwIcNtBSA=",
            grants = mapOf("A" to setOf(Action.READ), "A.B" to setOf(Action.WRITE), "A.B.C" to setOf(Action.EXECUTE)),
        ),
        "bob" to User(
            salt = "RLQxj9uRfDsmBBh6a041Lg==",
            passwordHash = "8B8h0SY0oVBVVsinxyHHPp/rgjKQM/6yRYannF0sXP0=",
            grants = mapOf("A.A8B" to setOf(Action.READ), "Tools" to setOf(Action.EXECUTE)),
        ),
    )

    fun check(login: String, password: String, actionName: String, resource: String, volumeText: String): Status {
        val user = users[login] ?: return Status.UNKNOWN_LOGIN
        if (!user.matchesPassword(password)) return Status.INVALID_PASSWORD

        val action = Action.values().firstOrNull { it.flagValue == actionName } ?: return Status.UNKNOWN_ACTION
        val volume = volumeText.toIntOrNull()?.takeIf { it >= 0 } ?: return Status.INVALID_RESOURCE_OR_VOLUME
        if (!resource.split('.').all(resourceName::matches)) return Status.INVALID_RESOURCE_OR_VOLUME

        val limit = volumeLimits[resource] ?: return Status.UNKNOWN_RESOURCE
        val allowed = user.grants.any { (path, actions) ->
            action in actions && (resource == path || resource.startsWith("$path."))
        }
        if (!allowed) return Status.ACCESS_DENIED
        return if (volume <= limit) Status.SUCCESS else Status.VOLUME_LIMIT_EXCEEDED
    }
}
