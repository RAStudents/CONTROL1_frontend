package studio.acmenra.control.feature.audit.data

import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditChange
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditEvent
import studio.acmenra.control.feature.audit.domain.AuditOption
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditOptions
import studio.acmenra.control.feature.audit.domain.AuditPage
import studio.acmenra.control.feature.audit.domain.AuditParticipant
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.domain.AuditResult
import studio.acmenra.control.feature.audit.domain.AuditValue
import studio.acmenra.control.feature.audit.domain.ParticipantKind
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

internal class MockAuditRepository(
    private val calendar: AuditCalendar,
    clock: Clock = Clock.System,
) : AuditRepository {
    private val operator = AuditParticipant(ParticipantKind.EMPLOYEE, "mock-operator", "Иван Петров")
    private val formerEmployee = AuditParticipant(ParticipantKind.EMPLOYEE, "mock-former", "Анна Смирнова")
    private val device = AuditParticipant(ParticipantKind.DEVICE, "mock-edge-12", "Edge-12")
    private val oldDevice = AuditParticipant(ParticipantKind.DEVICE, "mock-edge-07", "Edge-07")

    private val roleChanged = AuditOption("ROLE_CHANGED", "Изменены права сотрудника", null, null, "Сотрудники и права")
    private val deviceConfigured =
        AuditOption("DEVICE_SETTINGS_CHANGED", "Изменены настройки устройства", null, null, "Устройства")
    private val deviceRegistered =
        AuditOption("DEVICE_REGISTERED", "Устройство поставлено на учёт", null, null, "Устройства")
    private val now = clock.now()
    private val records =
        List(15) { index ->
            when (index % 3) {
                0 ->
                    AuditDetails(
                        event(index, roleChanged, operator),
                        formerEmployee,
                        "Демо-запись об изменении роли сотрудника.",
                        listOf(AuditChange("Роль", AuditValue.Text("Наблюдатель"), AuditValue.Text("Оператор"))),
                    )

                1 ->
                    AuditDetails(
                        event(index, deviceConfigured, operator),
                        oldDevice,
                        "Демо-запись об изменении настроек устройства.",
                        listOf(AuditChange("Описание", AuditValue.Unknown, AuditValue.Text("Склад"))),
                    )

                else ->
                    AuditDetails(
                        event(index, deviceRegistered, device),
                        null,
                        "Демо-запись о постановке устройства на учёт.",
                        emptyList(),
                    )
            }
        }

    override suspend fun events(
        companyId: String,
        query: AuditQuery,
        cursor: String?,
    ): AuditResult<AuditPage> {
        val offset = parseCursor(cursor) ?: return AuditResult.Failure.INVALID_CURSOR
        val matching = matchingRecords(companyId, query)
        val page = matching.drop(offset).take(PAGE_SIZE)
        val next = (offset + page.size).takeIf { it < matching.size }?.toString()
        return AuditResult.Success(AuditPage(page.map(AuditDetails::event), next, records.isNotEmpty()))
    }

    override suspend fun details(
        companyId: String,
        query: AuditQuery,
        eventId: String,
    ): AuditResult<AuditDetails> =
        matchingRecords(companyId, query)
            .firstOrNull { it.event.id == eventId }
            ?.let { AuditResult.Success(it) }
            ?: AuditResult.Failure.NOT_FOUND

    override suspend fun options(
        companyId: String,
        kind: AuditOptionKind,
        query: String,
        cursor: String?,
    ): AuditResult<AuditOptions> {
        if (cursor != null) return AuditResult.Failure.INVALID_CURSOR
        val options =
            when (kind) {
                AuditOptionKind.EMPLOYEES -> listOf(operator.option(), formerEmployee.option("DELETED"))
                AuditOptionKind.DEVICES -> listOf(device.option(), oldDevice.option("DECOMMISSIONED"))
                AuditOptionKind.ACTIONS -> listOf(roleChanged, deviceConfigured, deviceRegistered)
            }
        val matching = options.filter { it.label.contains(query.trim(), ignoreCase = true) }
        return AuditResult.Success(AuditOptions(matching, nextCursor = null))
    }

    private fun event(
        index: Int,
        action: AuditOption,
        actor: AuditParticipant,
    ): AuditEvent =
        AuditEvent(
            id = "mock-audit-$index",
            occurredAt = now - (index * 4).hours,
            actionCode = action.id,
            group = "Демо · ${action.group}",
            title = action.label,
            actor = actor,
        )

    private fun matchingRecords(
        companyId: String,
        query: AuditQuery,
    ): List<AuditDetails> {
        val bounds = query.period.utcBounds(calendar.zone)
        return records
            .filter { details ->
                val event = details.event
                val participants = listOfNotNull(event.actor, details.target)
                event.occurredAt >= bounds.from &&
                    event.occurredAt < bounds.toExclusive &&
                    (query.actionCodes.isEmpty() || event.actionCode in query.actionCodes) &&
                    participants.matches(ParticipantKind.EMPLOYEE, query.employeeIds) &&
                    participants.matches(ParticipantKind.DEVICE, query.deviceIds)
            }.map { details ->
                details.copy(event = details.event.copy(id = "$companyId-${details.event.id}"))
            }
    }

    private fun List<AuditParticipant>.matches(
        kind: ParticipantKind,
        ids: Set<String>,
    ): Boolean = ids.isEmpty() || any { it.kind == kind && it.id in ids }

    private fun AuditParticipant.option(status: String? = null): AuditOption =
        AuditOption(id = requireNotNull(id), label = requireNotNull(name), secondaryLabel = null, status = status)

    private fun parseCursor(cursor: String?): Int? =
        if (cursor == null) 0 else cursor.toIntOrNull()?.takeIf { it in 1 until records.size }

    private companion object {
        const val PAGE_SIZE = 8
    }
}
