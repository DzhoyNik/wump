package wump.domain

internal class ResourcePath private constructor(val value: String) {
    fun isAtOrBelow(ancestor: String): Boolean = value == ancestor || value.startsWith("$ancestor.")

    companion object {
        private val resourceName = Regex("[A-Za-z0-9_]{1,20}")

        fun parse(value: String): ResourcePath? =
            if (value.split('.').all(resourceName::matches)) ResourcePath(value) else null
    }
}
