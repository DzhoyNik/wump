package wump.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "app_users")
internal class UserEntity(
    username: String,
    passwordSalt: ByteArray,
    passwordHash: ByteArray,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "login", nullable = false, unique = true)
    var username: String = username
        protected set

    @Column(name = "password_salt", nullable = false, length = 16)
    var passwordSalt: ByteArray = passwordSalt
        protected set

    @Column(name = "password_hash", nullable = false, length = 32)
    var passwordHash: ByteArray = passwordHash
        protected set
}
