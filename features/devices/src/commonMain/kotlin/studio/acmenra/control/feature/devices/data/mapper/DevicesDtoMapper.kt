package studio.acmenra.control.feature.devices.data.mapper

import kotlinx.serialization.json.Json
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DevicesErrorEnvelopeDto
import studio.acmenra.control.feature.devices.data.model.DevicesOverviewDto
import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DeviceStatus
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview

object DevicesDtoMapper {
    private val errorJson =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    fun toDomain(dto: DeviceLocationDto): DeviceLocation =
        DeviceLocation(
            id = dto.id,
            name = dto.name,
        )

    fun toDomain(dto: DeviceItemDto): DeviceItem =
        DeviceItem(
            id = dto.id,
            locationId = dto.locationId,
            externalId = dto.externalId,
            name = dto.name,
            status = parseStatus(dto.status),
        )

    fun toDomain(dto: DevicesOverviewDto): DevicesOverview =
        DevicesOverview(
            locations = dto.locations.map(::toDomain),
            devices = dto.devices.map(::toDomain),
        )

    fun parseStatus(raw: String): DeviceStatus =
        when (raw.uppercase()) {
            "ONLINE_OK" -> DeviceStatus.ONLINE_OK
            "WARNING" -> DeviceStatus.WARNING
            "ERROR" -> DeviceStatus.ERROR
            else -> DeviceStatus.UNKNOWN
        }

    fun toOperationError(error: NetworkError): DevicesOperationError =
        when (error) {
            is NetworkError.Connectivity -> DevicesOperationError.Network(error.message)
            is NetworkError.Serialization -> DevicesOperationError.Unknown(error.message)
            is NetworkError.Unknown -> DevicesOperationError.Unknown(error.message)
            is NetworkError.Http -> mapHttpError(error)
        }

    private fun mapHttpError(error: NetworkError.Http): DevicesOperationError {
        val envelope =
            error.errorBody
                ?.takeIf { it.isNotBlank() }
                ?.let { body -> runCatching { errorJson.decodeFromString<DevicesErrorEnvelopeDto>(body) }.getOrNull() }
        val message = envelope?.message ?: error.message
        val code = envelope?.errorCode ?: envelope?.error

        return when (error.statusCode) {
            403 -> DevicesOperationError.PermissionDenied(message)
            404 -> DevicesOperationError.NotFound(message)
            409 -> DevicesOperationError.Conflict(errorCode = code, message = message)
            422 ->
                DevicesOperationError.ValidationError(
                    message = message,
                    invalidFields = envelope?.invalidFields.orEmpty(),
                )
            423 -> DevicesOperationError.Locked(message)
            else -> DevicesOperationError.Unknown(message)
        }
    }
}
