import java.util.Base64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import wump.application.AccessControl
import wump.application.AccessDecision
import wump.application.AccountRepository
import wump.application.PasswordHash
import wump.application.ResourceCatalog
import wump.domain.Action
import wump.domain.ResourcePath
import wump.infrastructure.Sha256PasswordVerifier

class AccessControlTest {
    private val data = TestAccessData()
    private val accessControl = AccessControl(data, data, Sha256PasswordVerifier())

    @Test
    fun shouldGrantReadInheritedFromParent() {
        assertEquals(AccessDecision.SUCCESS, checkAsAlice())
    }

    @Test
    fun shouldGrantWriteInheritedFromCloserParent() {
        assertEquals(AccessDecision.SUCCESS, checkAsAlice(action = "write", resource = "A.B.C.f_d", volume = "5"))
    }

    @Test
    fun shouldGrantExecuteInheritedFromTools() {
        val result = accessControl.check("bob", "hunter2", "execute", "Tools.Run", "10")

        assertEquals(AccessDecision.SUCCESS, result)
    }

    @Test
    fun shouldDenyWriteOnSiblingBranch() {
        assertEquals(AccessDecision.ACCESS_DENIED, checkAsAlice(action = "write", resource = "A.A8B.C"))
    }

    @Test
    fun shouldRejectUnknownLogin() {
        val result = accessControl.check("nobody", "wrong", "read", "A.B.C", "10")

        assertEquals(AccessDecision.UNKNOWN_LOGIN, result)
    }

    @Test
    fun shouldRejectWrongPasswordBeforeValidatingRequest() {
        val result = checkAsAlice(password = "wrong", action = "delete", resource = "A..C")

        assertEquals(AccessDecision.INVALID_PASSWORD, result)
    }

    @Test
    fun shouldRejectUnknownActionBeforeValidatingPath() {
        assertEquals(AccessDecision.UNKNOWN_ACTION, checkAsAlice(action = "delete", resource = "A..C"))
    }

    @Test
    fun shouldReportMissingResourceBeforeCheckingGrant() {
        val result = accessControl.check("bob", "hunter2", "read", "A.B.Missing", "10")

        assertEquals(AccessDecision.UNKNOWN_RESOURCE, result)
    }

    @Test
    fun shouldRejectMalformedResourcePath() {
        assertEquals(AccessDecision.INVALID_RESOURCE_OR_VOLUME, checkAsAlice(resource = "A..C"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "-1", "1.5", "2147483648"])
    fun shouldRejectInvalidVolume(volume: String) {
        assertEquals(AccessDecision.INVALID_RESOURCE_OR_VOLUME, checkAsAlice(volume = volume))
    }

    @Test
    fun shouldAcceptZeroVolume() {
        assertEquals(AccessDecision.SUCCESS, checkAsAlice(volume = "0"))
    }

    @Test
    fun shouldAcceptVolumeAtRequestedResourceLimit() {
        assertEquals(AccessDecision.SUCCESS, checkAsAlice(volume = "20"))
    }

    @Test
    fun shouldRejectVolumeAboveRequestedResourceLimit() {
        assertEquals(AccessDecision.VOLUME_LIMIT_EXCEEDED, checkAsAlice(volume = "21"))
    }

    @Test
    fun shouldCheckAccessBeforeComparingVolumeWithLimit() {
        val result = accessControl.check("bob", "hunter2", "write", "A.B.C.f_d", "6")

        assertEquals(AccessDecision.ACCESS_DENIED, result)
    }

    private fun checkAsAlice(
        password: String = "qwerty",
        action: String = "read",
        resource: String = "A.B.C",
        volume: String = "10",
    ): AccessDecision = accessControl.check("alice", password, action, resource, volume)
}

private class TestAccessData : AccountRepository, ResourceCatalog {
    private val decoder = Base64.getDecoder()
    private val accounts = mapOf(
        "alice" to PasswordHash(
            decoder.decode("Tq74PJG0mR0ZA1xt3MYXOw=="),
            decoder.decode("1x+LzFPHJsqr7xMI438KR6LwJ68wdL0FvrXwIcNtBSA="),
        ),
        "bob" to PasswordHash(
            decoder.decode("RLQxj9uRfDsmBBh6a041Lg=="),
            decoder.decode("8B8h0SY0oVBVVsinxyHHPp/rgjKQM/6yRYannF0sXP0="),
        ),
    )
    private val volumeLimits = mapOf("A.B.C" to 20, "A.B.C.f_d" to 5, "A.A8B.C" to 15, "Tools.Run" to 10)
    private val grants = mapOf(
        ("alice" to Action.READ) to listOf("A"),
        ("alice" to Action.WRITE) to listOf("A.B"),
        ("bob" to Action.READ) to listOf("A.A8B"),
        ("bob" to Action.EXECUTE) to listOf("Tools"),
    )

    override fun findPasswordHash(login: String): PasswordHash? = accounts[login]

    override fun findVolumeLimit(path: ResourcePath): Int? = volumeLimits[path.value]

    override fun findGrantedPaths(login: String, action: Action): List<String> = grants[login to action].orEmpty()
}
