package studio.acmenra.control.feature.devices.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeviceLocationDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
)

@Serializable
data class DeviceItemDto(
    @SerialName("id") val id: String,
    @SerialName("location_id") val locationId: String,
    @SerialName("external_id") val externalId: String,
    @SerialName("name") val name: String,
    @SerialName("status") val status: String = "UNKNOWN",
)

@Serializable
data class DevicesOverviewDto(
    @SerialName("locations") val locations: List<DeviceLocationDto> = emptyList(),
    @SerialName("devices") val devices: List<DeviceItemDto> = emptyList(),
)

@Serializable
data class LocationRequestDto(
    @SerialName("name") val name: String,
)

@Serializable
data class DeviceRequestDto(
    @SerialName("location_id") val locationId: String,
    @SerialName("external_id") val externalId: String,
    @SerialName("name") val name: String,
)

@Serializable
data class DevicesErrorEnvelopeDto(
    @SerialName("error_code") val errorCode: String? = null,
    @SerialName("error") val error: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("invalid_fields") val invalidFields: List<String> = emptyList(),
)
