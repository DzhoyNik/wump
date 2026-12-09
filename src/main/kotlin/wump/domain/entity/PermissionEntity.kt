package wump.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import wump.domain.Action

@Entity
@Table(
    name = "resource_grants",
    uniqueConstraints = [UniqueConstraint(columnNames = ["user_id", "resource_id", "action_name"])],
)
internal class PermissionEntity(
    user: UserEntity,
    resource: ResourceEntity,
    action: Action,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    var user: UserEntity = user
        protected set

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id", nullable = false)
    var resource: ResourceEntity = resource
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "action_name", nullable = false, length = 7)
    var action: Action = action
        protected set
}
