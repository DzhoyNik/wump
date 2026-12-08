import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class AccessControlTest {
    @Test
    fun shouldGrantReadInheritedFromParent() {
        assertEquals(Status.SUCCESS, checkAsAlice())
    }

    @Test
    fun shouldGrantWriteInheritedFromCloserParent() {
        assertEquals(Status.SUCCESS, checkAsAlice(action = "write", resource = "A.B.C.f_d", volume = "5"))
    }

    @Test
    fun shouldGrantExecuteInheritedFromTools() {
        val result = AccessControl.check("bob", "hunter2", "execute", "Tools.Run", "10")

        assertEquals(Status.SUCCESS, result)
    }

    @Test
    fun shouldDenyWriteOnSiblingBranch() {
        assertEquals(Status.ACCESS_DENIED, checkAsAlice(action = "write", resource = "A.A8B.C"))
    }

    @Test
    fun shouldRejectUnknownLogin() {
        val result = AccessControl.check("nobody", "wrong", "read", "A.B.C", "10")

        assertEquals(Status.UNKNOWN_LOGIN, result)
    }

    @Test
    fun shouldRejectWrongPasswordBeforeValidatingRequest() {
        val result = checkAsAlice(password = "wrong", action = "delete", resource = "A..C")

        assertEquals(Status.INVALID_PASSWORD, result)
    }

    @Test
    fun shouldRejectUnknownActionBeforeValidatingPath() {
        assertEquals(Status.UNKNOWN_ACTION, checkAsAlice(action = "delete", resource = "A..C"))
    }

    @Test
    fun shouldReportMissingResourceBeforeCheckingGrant() {
        val result = AccessControl.check("bob", "hunter2", "read", "A.B.Missing", "10")

        assertEquals(Status.UNKNOWN_RESOURCE, result)
    }

    @Test
    fun shouldRejectMalformedResourcePath() {
        assertEquals(Status.INVALID_RESOURCE_OR_VOLUME, checkAsAlice(resource = "A..C"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "-1", "1.5", "2147483648"])
    fun shouldRejectInvalidVolume(volume: String) {
        assertEquals(Status.INVALID_RESOURCE_OR_VOLUME, checkAsAlice(volume = volume))
    }

    @Test
    fun shouldAcceptZeroVolume() {
        assertEquals(Status.SUCCESS, checkAsAlice(volume = "0"))
    }

    @Test
    fun shouldAcceptVolumeAtRequestedResourceLimit() {
        assertEquals(Status.SUCCESS, checkAsAlice(volume = "20"))
    }

    @Test
    fun shouldRejectVolumeAboveRequestedResourceLimit() {
        assertEquals(Status.VOLUME_LIMIT_EXCEEDED, checkAsAlice(volume = "21"))
    }

    @Test
    fun shouldCheckAccessBeforeComparingVolumeWithLimit() {
        val result = AccessControl.check("bob", "hunter2", "write", "A.B.C.f_d", "6")

        assertEquals(Status.ACCESS_DENIED, result)
    }

    private fun checkAsAlice(
        password: String = "qwerty",
        action: String = "read",
        resource: String = "A.B.C",
        volume: String = "10",
    ): Status = AccessControl.check("alice", password, action, resource, volume)
}
