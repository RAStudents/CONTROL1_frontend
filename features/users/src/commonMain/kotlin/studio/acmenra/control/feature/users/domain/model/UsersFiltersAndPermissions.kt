package studio.acmenra.control.feature.users.domain.model

import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.TenantPermission

enum class CompanyStateFilter {
    ALL,
    ACTIVE,
    SUSPENDED,
    EXPIRED,
}

enum class FirstLoginFilter {
    ALL,
    PENDING,
    LOGGED_IN,
}

enum class CompanyRoleFilter {
    ALL,
    ADMINISTRATOR,
    OPERATOR,
    OBSERVER,
    CUSTOM,
}

enum class MembershipTermFilter {
    ALL,
    PERMANENT,
    TEMPORARY,
}

enum class GrantTermFilter {
    ALL,
    PERMANENT,
    TEMPORARY,
}

enum class GlobalAccountStatusFilter {
    ALL,
    ACTIVE,
    FROZEN,
}

enum class GlobalScopeFilter {
    ALL,
    GLOBAL_ADMIN,
    NO_COMPANIES,
    HAS_SUPPORT_GRANT,
}

enum class GlobalUsersSort {
    EMAIL_ASC,
    CREATED_DESC,
    LAST_LOGIN_DESC,
}

enum class TenantRolePreset {
    ADMINISTRATOR,
    OPERATOR,
    OBSERVER,
    CUSTOM,
}

data class CompanyUsersFilter(
    val searchQuery: String = "",
    val state: CompanyStateFilter = CompanyStateFilter.ALL,
    val firstLogin: FirstLoginFilter = FirstLoginFilter.ALL,
    val role: CompanyRoleFilter = CompanyRoleFilter.ALL,
    val term: MembershipTermFilter = MembershipTermFilter.ALL,
)

data class CompanyGrantsFilter(
    val searchQuery: String = "",
    val term: GrantTermFilter = GrantTermFilter.ALL,
)

data class GlobalUsersQuery(
    val search: String = "",
    val accountStatus: GlobalAccountStatusFilter = GlobalAccountStatusFilter.ALL,
    val firstLogin: FirstLoginFilter = FirstLoginFilter.ALL,
    val scope: GlobalScopeFilter = GlobalScopeFilter.ALL,
    val sort: GlobalUsersSort = GlobalUsersSort.EMAIL_ASC,
    val limit: Int = 50,
    val cursor: String? = null,
)

enum class PermissionLockReason {
    NONE,
    SELF_EDIT,
    OUTSIDE_GRANTABLE,
    MISSING_PREREQUISITE,
    REQUIRED_BY_LOCKED_PERMISSION,
}

object TenantPermissionCatalog {
    val ADMINISTRATOR_PERMISSIONS: Set<TenantPermission> = TenantPermission.entries.toSet()

    val OPERATOR_PERMISSIONS: Set<TenantPermission> =
        setOf(
            TenantPermission.EVENTS_READ,
            TenantPermission.EVENTS_REVIEW,
            TenantPermission.DEVICES_READ,
            TenantPermission.REPORTS_READ,
            TenantPermission.DICTIONARIES_READ,
        )

    val OBSERVER_PERMISSIONS: Set<TenantPermission> =
        setOf(
            TenantPermission.EVENTS_READ,
            TenantPermission.DEVICES_READ,
            TenantPermission.REPORTS_READ,
            TenantPermission.DICTIONARIES_READ,
        )

    val PREREQUISITES: Map<TenantPermission, Set<TenantPermission>> =
        mapOf(
            TenantPermission.EVENTS_REVIEW to setOf(TenantPermission.EVENTS_READ),
            TenantPermission.DEVICES_CREATE to setOf(TenantPermission.DEVICES_READ),
            TenantPermission.DEVICES_UPDATE to setOf(TenantPermission.DEVICES_READ),
            TenantPermission.DEVICES_DELETE to setOf(TenantPermission.DEVICES_READ),
            TenantPermission.REPORTS_EXPORT to setOf(TenantPermission.REPORTS_READ, TenantPermission.EVENTS_READ),
            TenantPermission.DICTIONARIES_MANAGE to setOf(TenantPermission.DICTIONARIES_READ),
            TenantPermission.USERS_MANAGE to setOf(TenantPermission.USERS_READ),
        )

    fun resolveCanonicalRolePreset(permissions: Set<TenantPermission>): TenantRolePreset =
        when (permissions) {
            ADMINISTRATOR_PERMISSIONS -> TenantRolePreset.ADMINISTRATOR
            OPERATOR_PERMISSIONS -> TenantRolePreset.OPERATOR
            OBSERVER_PERMISSIONS -> TenantRolePreset.OBSERVER
            else -> TenantRolePreset.CUSTOM
        }

    fun resolveRolePreset(permissions: Set<TenantPermission>): TenantRolePreset =
        resolveCanonicalRolePreset(permissions)

    /**
     * Определяет активный пресет в редакторе с учётом доступных администратору прав без коллизий:
     * сначала проверяется точное совпадение с каноническим пресетом; при наличии заблокированных прав
     * вне полномочий администратора (`lockedExistingPermissions`) возвращается CUSTOM; иначе —
     * совпадение с непустым и не схлопнувшимся усечённым пресетом.
     */
    fun resolveEditorPreset(
        permissions: Set<TenantPermission>,
        grantablePermissions: Set<TenantPermission>,
        lockedExistingPermissions: Set<TenantPermission> = emptySet(),
    ): TenantRolePreset {
        val exact = resolveCanonicalRolePreset(permissions)
        if (exact != TenantRolePreset.CUSTOM) return exact
        if (lockedExistingPermissions.isNotEmpty() || (permissions - grantablePermissions).isNotEmpty()) {
            return TenantRolePreset.CUSTOM
        }

        val available = availablePresets(grantablePermissions)
        return when {
            TenantRolePreset.ADMINISTRATOR in available &&
                permissions == ADMINISTRATOR_PERMISSIONS.intersect(grantablePermissions) ->
                TenantRolePreset.ADMINISTRATOR

            TenantRolePreset.OPERATOR in available &&
                permissions == OPERATOR_PERMISSIONS.intersect(grantablePermissions) ->
                TenantRolePreset.OPERATOR

            TenantRolePreset.OBSERVER in available &&
                permissions == OBSERVER_PERMISSIONS.intersect(grantablePermissions) ->
                TenantRolePreset.OBSERVER

            else -> TenantRolePreset.CUSTOM
        }
    }

    /** Возвращает пресеты, которые не пусты и не схлопнулись до более узкого пресета. */
    fun availablePresets(grantablePermissions: Set<TenantPermission>): Set<TenantRolePreset> {
        val effObserver = OBSERVER_PERMISSIONS.intersect(grantablePermissions)
        val effOperator = OPERATOR_PERMISSIONS.intersect(grantablePermissions)
        val effAdmin = ADMINISTRATOR_PERMISSIONS.intersect(grantablePermissions)

        return buildSet {
            if (effObserver.isNotEmpty()) add(TenantRolePreset.OBSERVER)
            if (effOperator.isNotEmpty() && effOperator != effObserver) add(TenantRolePreset.OPERATOR)
            if (effAdmin.isNotEmpty() && effAdmin != effOperator && effAdmin != effObserver) {
                add(TenantRolePreset.ADMINISTRATOR)
            }
        }
    }

    fun applyPreset(
        preset: TenantRolePreset,
        grantablePermissions: Set<TenantPermission>,
        lockedExistingPermissions: Set<TenantPermission> = emptySet(),
    ): Set<TenantPermission> {
        val requiredForLocked =
            lockedExistingPermissions
                .flatMap(::collectTransitivePrerequisites)
                .toSet()
                .intersect(grantablePermissions)
        val lockedClosure = lockedExistingPermissions + requiredForLocked
        val raw =
            when (preset) {
                TenantRolePreset.ADMINISTRATOR -> ADMINISTRATOR_PERMISSIONS
                TenantRolePreset.OPERATOR -> OPERATOR_PERMISSIONS
                TenantRolePreset.OBSERVER -> OBSERVER_PERMISSIONS
                TenantRolePreset.CUSTOM -> return lockedClosure
            }
        return raw.intersect(grantablePermissions) + lockedClosure
    }

    fun lockReason(
        permission: TenantPermission,
        current: Set<TenantPermission>,
        grantablePermissions: Set<TenantPermission>,
        isSelf: Boolean,
    ): PermissionLockReason {
        if (isSelf) return PermissionLockReason.SELF_EDIT
        if (permission !in grantablePermissions) return PermissionLockReason.OUTSIDE_GRANTABLE
        val checked = permission in current
        if (!checked) {
            val missingPrereqs = collectTransitivePrerequisites(permission) - current
            if (!grantablePermissions.containsAll(missingPrereqs)) {
                return PermissionLockReason.MISSING_PREREQUISITE
            }
        } else {
            val lockedExisting = current - grantablePermissions
            if ((collectTransitiveDependents(permission) intersect lockedExisting).isNotEmpty()) {
                return PermissionLockReason.REQUIRED_BY_LOCKED_PERMISSION
            }
        }
        return PermissionLockReason.NONE
    }

    fun togglePermission(
        current: Set<TenantPermission>,
        target: TenantPermission,
        enabled: Boolean,
        grantablePermissions: Set<TenantPermission>,
    ): Set<TenantPermission> {
        if (target !in grantablePermissions) {
            return current
        }
        val next = current.toMutableSet()
        if (enabled) {
            val missingPrereqs = collectTransitivePrerequisites(target) - current
            if (!grantablePermissions.containsAll(missingPrereqs)) {
                return current
            }
            next.add(target)
            next.addAll(missingPrereqs)
        } else {
            val lockedExisting = current - grantablePermissions
            if ((collectTransitiveDependents(target) intersect lockedExisting).isNotEmpty()) {
                return current
            }
            next.remove(target)
            removeMissingDependents(next)
        }
        return next
    }

    fun collectTransitiveDependents(permission: TenantPermission): Set<TenantPermission> {
        val dependents = linkedSetOf<TenantPermission>()
        val queue = ArrayDeque<TenantPermission>()
        queue.add(permission)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for ((candidate, prereqs) in PREREQUISITES) {
                if (current in prereqs && dependents.add(candidate)) {
                    queue.addLast(candidate)
                }
            }
        }
        return dependents
    }

    fun normalizeWithDependencies(permissions: Set<TenantPermission>): Set<TenantPermission> {
        val result = permissions.toMutableSet()
        for (permission in permissions) {
            result.addAll(collectTransitivePrerequisites(permission))
        }
        return result
    }

    fun prerequisitesFor(permission: TenantPermission): Set<TenantPermission> =
        collectTransitivePrerequisites(permission)

    private fun collectTransitivePrerequisites(permission: TenantPermission): Set<TenantPermission> {
        val visited = linkedSetOf<TenantPermission>()
        val queue = ArrayDeque(PREREQUISITES[permission].orEmpty())
        while (queue.isNotEmpty()) {
            val prereq = queue.removeFirst()
            if (visited.add(prereq)) {
                PREREQUISITES[prereq].orEmpty().forEach(queue::addLast)
            }
        }
        return visited
    }

    private fun removeMissingDependents(current: MutableSet<TenantPermission>) {
        var changed = true
        while (changed) {
            changed = false
            val toRemove =
                current.filter { perm ->
                    val required = PREREQUISITES[perm].orEmpty()
                    !current.containsAll(required)
                }
            if (toRemove.isNotEmpty()) {
                current.removeAll(toRemove.toSet())
                changed = true
            }
        }
    }
}

object AccountFreezeCatalog {
    val SELECTABLE_CAUSES: List<RestrictionType> =
        listOf(
            RestrictionType.ADMIN_BLOCKED,
            RestrictionType.TERMS_VIOLATION,
            RestrictionType.SECURITY_COMPROMISE,
            RestrictionType.OTHER,
        )
}

object CompanyUsersFilterEngine {
    fun filterMembers(
        members: List<CompanyMemberItem>,
        filter: CompanyUsersFilter,
    ): List<CompanyMemberItem> {
        val query = filter.searchQuery.trim()
        return members.filter { member ->
            val matchesQuery =
                query.isEmpty() ||
                    member.fullName.contains(query, ignoreCase = true) ||
                    member.email.contains(query, ignoreCase = true) ||
                    member.position?.contains(query, ignoreCase = true) == true

            val matchesState =
                when (filter.state) {
                    CompanyStateFilter.ALL -> true
                    CompanyStateFilter.ACTIVE -> member.effectiveState == DerivedMembershipState.ACTIVE
                    CompanyStateFilter.SUSPENDED -> member.effectiveState == DerivedMembershipState.SUSPENDED
                    CompanyStateFilter.EXPIRED -> member.effectiveState == DerivedMembershipState.EXPIRED
                }

            val matchesFirstLogin =
                when (filter.firstLogin) {
                    FirstLoginFilter.ALL -> true
                    FirstLoginFilter.PENDING -> member.isPendingFirstLogin
                    FirstLoginFilter.LOGGED_IN -> !member.isPendingFirstLogin
                }

            val preset = TenantPermissionCatalog.resolveRolePreset(member.tenantPermissions)
            val matchesRole =
                when (filter.role) {
                    CompanyRoleFilter.ALL -> true
                    CompanyRoleFilter.ADMINISTRATOR -> preset == TenantRolePreset.ADMINISTRATOR
                    CompanyRoleFilter.OPERATOR -> preset == TenantRolePreset.OPERATOR
                    CompanyRoleFilter.OBSERVER -> preset == TenantRolePreset.OBSERVER
                    CompanyRoleFilter.CUSTOM -> preset == TenantRolePreset.CUSTOM
                }

            val matchesTerm =
                when (filter.term) {
                    MembershipTermFilter.ALL -> true
                    MembershipTermFilter.PERMANENT -> member.isPermanent
                    MembershipTermFilter.TEMPORARY -> !member.isPermanent
                }

            matchesQuery && matchesState && matchesFirstLogin && matchesRole && matchesTerm
        }
    }

    fun filterGrants(
        grants: List<CompanySupportGrantItem>,
        filter: CompanyGrantsFilter,
    ): List<CompanySupportGrantItem> {
        val query = filter.searchQuery.trim()
        return grants.filter { grant ->
            val matchesQuery =
                query.isEmpty() ||
                    grant.email.contains(query, ignoreCase = true) ||
                    grant.ticketReference?.contains(query, ignoreCase = true) == true

            val matchesTerm =
                when (filter.term) {
                    GrantTermFilter.ALL -> true
                    GrantTermFilter.PERMANENT -> grant.isPermanent
                    GrantTermFilter.TEMPORARY -> !grant.isPermanent
                }

            matchesQuery && matchesTerm
        }
    }
}
