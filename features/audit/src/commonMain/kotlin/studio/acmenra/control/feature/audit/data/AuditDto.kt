package studio.acmenra.control.feature.audit.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import studio.acmenra.control.feature.audit.domain.AuditChange
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditEvent
import studio.acmenra.control.feature.audit.domain.AuditOption
import studio.acmenra.control.feature.audit.domain.AuditOptions
import studio.acmenra.control.feature.audit.domain.AuditPage
import studio.acmenra.control.feature.audit.domain.AuditParticipant
import studio.acmenra.control.feature.audit.domain.AuditValue
import studio.acmenra.control.feature.audit.domain.ParticipantKind
import kotlin.time.Instant

@Serializable
internal data class AuditPageDto(
    val items: List<AuditEventDto>,
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("has_any_events") val hasAnyEvents: Boolean,
) {
    fun toDomain() = AuditPage(items.map(AuditEventDto::toDomain), nextCursor, hasAnyEvents)
}

@Serializable
internal data class AuditEventDto(
    @SerialName("event_id") val id: String,
    @SerialName("occurred_at") val occurredAt: Instant,
    @SerialName("action_code") val actionCode: String,
    val group: String? = null,
    val title: String? = null,
    val actor: AuditParticipantDto? = null,
    val target: AuditParticipantDto? = null,
    val text: String? = null,
    val changes: List<JsonObject> = emptyList(),
) {
    fun toDomain() = AuditEvent(id, occurredAt, actionCode, group, title, actor?.toDomain())

    fun toDetails() = AuditDetails(toDomain(), target?.toDomain(), text, changes.mapNotNull(::auditChange))
}

@Serializable
internal data class AuditParticipantDto(
    val type: String? = null,
    val id: String? = null,
    val name: String? = null,
) {
    fun toDomain() =
        AuditParticipant(ParticipantKind.entries.find { it.name == type } ?: ParticipantKind.UNKNOWN, id, name)
}

@Serializable
internal data class AuditOptionsDto(
    val items: List<AuditOptionDto> = emptyList(),
    val groups: List<AuditActionGroupDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
) {
    fun toDomain() =
        AuditOptions(
            items =
                items.map { AuditOption(it.id, it.label, it.secondaryLabel, it.status) } +
                    groups.flatMap { group ->
                        group.items.map { AuditOption(it.code, it.label, null, null, group.label) }
                    },
            nextCursor = nextCursor,
        )
}

@Serializable
internal data class AuditOptionDto(
    val id: String,
    val label: String,
    @SerialName("secondary_label") val secondaryLabel: String? = null,
    val status: String? = null,
)

@Serializable
internal data class AuditActionGroupDto(
    val label: String,
    val items: List<AuditActionDto>,
)

@Serializable
internal data class AuditActionDto(
    val code: String,
    val label: String,
)

private fun auditChange(fields: JsonObject): AuditChange? {
    val label = (fields["label"] as? JsonPrimitive)?.content ?: return null
    if ((fields["values_redacted"] as? JsonPrimitive)?.content == "true") {
        return AuditChange(label, AuditValue.Unknown, AuditValue.Unknown)
    }
    return AuditChange(label, fields["before"].toAuditValue(), fields["after"].toAuditValue())
}

private fun JsonElement?.toAuditValue(): AuditValue =
    when (this) {
        null -> AuditValue.Unknown
        JsonNull -> AuditValue.Empty
        is JsonPrimitive -> AuditValue.Text(content)
        else -> AuditValue.Text(toString())
    }
