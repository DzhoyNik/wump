package wump.application

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import wump.domain.Action
import wump.domain.ResourcePath

internal enum class AccessDecision {
    SUCCESS,
    INVALID_PASSWORD,
    UNKNOWN_LOGIN,
    UNKNOWN_ACTION,
    ACCESS_DENIED,
    UNKNOWN_RESOURCE,
    INVALID_RESOURCE_OR_VOLUME,
    VOLUME_LIMIT_EXCEEDED,
}

@Service
internal class AccessControl @Autowired constructor(
    private val accounts: AccountRepository,
    private val resources: ResourceCatalog,
    private val passwordVerifier: PasswordVerifier,
) {
    fun check(login: String, password: String, actionName: String, resource: String, volumeText: String): AccessDecision {
        val passwordHash = accounts.findPasswordHash(login) ?: return AccessDecision.UNKNOWN_LOGIN
        if (!passwordVerifier.matches(password, passwordHash)) return AccessDecision.INVALID_PASSWORD

        val action = Action.values().firstOrNull { it.flagValue == actionName } ?: return AccessDecision.UNKNOWN_ACTION
        val volume = volumeText.toIntOrNull()?.takeIf { it >= 0 } ?: return AccessDecision.INVALID_RESOURCE_OR_VOLUME
        val requestedPath = ResourcePath.parse(resource) ?: return AccessDecision.INVALID_RESOURCE_OR_VOLUME

        val limit = resources.findVolumeLimit(requestedPath) ?: return AccessDecision.UNKNOWN_RESOURCE
        val allowed = accounts.findGrantedPaths(login, action).any(requestedPath::isAtOrBelow)
        if (!allowed) return AccessDecision.ACCESS_DENIED
        return if (volume <= limit) AccessDecision.SUCCESS else AccessDecision.VOLUME_LIMIT_EXCEEDED
    }
}
