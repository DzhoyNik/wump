package wump.infrastructure

import java.security.MessageDigest
import org.springframework.stereotype.Component
import wump.application.PasswordHash
import wump.application.PasswordVerifier

@Component
internal class Sha256PasswordVerifier : PasswordVerifier {
    override fun matches(password: String, passwordHash: PasswordHash): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(passwordHash.salt)
        val actualHash = digest.digest(password.toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(passwordHash.hash, actualHash)
    }
}
