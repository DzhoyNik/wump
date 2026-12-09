package wump.application

import wump.domain.Action
import wump.domain.ResourcePath

internal class PasswordHash(val salt: ByteArray, val hash: ByteArray)

internal interface AccountRepository {
    fun findPasswordHash(login: String): PasswordHash?

    fun findGrantedPaths(login: String, action: Action): List<String>
}

internal fun interface ResourceCatalog {
    fun findVolumeLimit(path: ResourcePath): Int?
}

internal fun interface PasswordVerifier {
    fun matches(password: String, passwordHash: PasswordHash): Boolean
}
