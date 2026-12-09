import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import wump.domain.ResourcePath

class ResourcePathTest {
    @ParameterizedTest
    @ValueSource(strings = ["A", "A.A8B.C.f_d", "A.12345678901234567890"])
    fun shouldPreserveValidPath(path: String) {
        assertEquals(path, ResourcePath.parse(path)?.value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", ".A", "A.", "A..B", "A.B-C", "A.Ж", "A.123456789012345678901", " A"])
    fun shouldRejectInvalidPath(path: String) {
        assertNull(ResourcePath.parse(path))
    }

    @Test
    fun shouldRecognizeExactResource() {
        val path = requireNotNull(ResourcePath.parse("A.B"))

        assertTrue(path.isAtOrBelow("A.B"))
    }

    @Test
    fun shouldRecognizeDeepDescendant() {
        val path = requireNotNull(ResourcePath.parse("A.B.C.f_d"))

        assertTrue(path.isAtOrBelow("A.B"))
    }

    @Test
    fun shouldRejectPrefixThatIsNotACompleteSegment() {
        val path = requireNotNull(ResourcePath.parse("A.B2.C"))

        assertFalse(path.isAtOrBelow("A.B"))
    }

    @Test
    fun shouldMatchAncestorCaseSensitively() {
        val path = requireNotNull(ResourcePath.parse("A.b.C"))

        assertFalse(path.isAtOrBelow("A.B"))
    }
}
