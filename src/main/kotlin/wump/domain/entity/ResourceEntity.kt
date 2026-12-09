package wump.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

@Entity
@Table(name = "resources")
internal class ResourceEntity(
    resourcePath: String,
    volumeLimit: Int,
    parent: ResourceEntity? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @Column(name = "resource_path", nullable = false, unique = true)
    var resourcePath: String = resourcePath
        protected set

    @Column(name = "volume_limit", nullable = false)
    var volumeLimit: Int = volumeLimit
        protected set

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    var parent: ResourceEntity? = parent
        protected set
}
