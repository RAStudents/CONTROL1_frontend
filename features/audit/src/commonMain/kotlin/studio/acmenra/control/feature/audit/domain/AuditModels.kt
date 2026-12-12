package studio.acmenra.control.feature.audit.domain

import kotlinx.coroutines.Deferred
import studio.acmenra.control.core.access.domain.model.TenantContextState
import kotlin.time.Instant

data class AuditQuery(
    val period: AuditPeriod,
    val employeeIds: Set<String> = emptySet(),
    val deviceIds: Set<String> = emptySet(),
    val actionCodes: Set<String> = emptySet(),
) {
    val hasParticipantOrActionFilter: Boolean
        get() = employeeIds.isNotEmpty() || deviceIds.isNotEmpty() || actionCodes.isNotEmpty()
}

data class AuditPage(
    val items: List<AuditEvent>,
    val nextCursor: String?,
    val hasAnyEvents: Boolean,
)

data class AuditEvent(
    val id: String,
    val occurredAt: Instant,
    val actionCode: String,
    val group: String?,
    val title: String?,
    val actor: AuditParticipant?,
)

data class AuditParticipant(
    val kind: ParticipantKind,
    val id: String?,
    val name: String?,
)

enum class ParticipantKind { EMPLOYEE, DEVICE, SYSTEM, INCIDENT, UNKNOWN }

data class AuditDetails(
    val event: AuditEvent,
    val target: AuditParticipant?,
    val text: String?,
    val changes: List<AuditChange>,
)

data class AuditChange(
    val label: String,
    val before: AuditValue,
    val after: AuditValue,
)

sealed interface AuditValue {
    data object Unknown : AuditValue

    data object Empty : AuditValue

    data class Text(
        val value: String,
    ) : AuditValue
}

enum class AuditOptionKind(
    val wireValue: String,
) {
    EMPLOYEES("employees"),
    DEVICES("devices"),
    ACTIONS("actions"),
}

data class AuditOption(
    val id: String,
    val label: String,
    val secondaryLabel: String?,
    val status: String?,
    val group: String? = null,
)

data class AuditOptions(
    val items: List<AuditOption>,
    val nextCursor: String?,
)

sealed interface AuditResult<out T> {
    data class Success<T>(
        val data: T,
    ) : AuditResult<T>

    data class Forbidden(
        val revalidation: Deferred<TenantContextState?>?,
    ) : AuditResult<Nothing>

    enum class Failure : AuditResult<Nothing> {
        NOT_FOUND,
        INVALID_CURSOR,
        UNAVAILABLE,
    }
}

interface AuditRepository {
    suspend fun events(
        companyId: String,
        query: AuditQuery,
        cursor: String? = null,
    ): AuditResult<AuditPage>

    suspend fun details(
        companyId: String,
        query: AuditQuery,
        eventId: String,
    ): AuditResult<AuditDetails>

    suspend fun options(
        companyId: String,
        kind: AuditOptionKind,
        query: String = "",
        cursor: String? = null,
    ): AuditResult<AuditOptions>
}
