package studio.acmenra.control.feature.devices.presentation

import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview
import studio.acmenra.control.feature.devices.domain.model.LocationWithDevices
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal fun generateIdempotencyKey(): String = Uuid.random().toString()

data class LocationFormState(
    val locationId: String? = null,
    val name: String = "",
    val idempotencyKey: String = generateIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val confirmDelete: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEdit: Boolean get() = locationId != null
    val isValid: Boolean get() = name.trim().length in 1..120
}

data class DeviceFormState(
    val deviceId: String? = null,
    val name: String = "",
    val externalId: String = "",
    val selectedLocationId: String? = null,
    val idempotencyKey: String = generateIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val confirmDelete: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEdit: Boolean get() = deviceId != null
    val isValid: Boolean
        get() {
            val trimmedName = name.trim()
            val trimmedExt = externalId.trim()
            return trimmedName.length in 1..120 &&
                trimmedExt.length in 1..128 &&
                !trimmedExt.any { it.isWhitespace() } &&
                !selectedLocationId.isNullOrBlank()
        }
}

data class DevicesUiState(
    val companyId: String = "",
    val isLoading: Boolean = true,
    val initialLoadError: Boolean = false,
    val searchQuery: String = "",
    val overview: DevicesOverview? = null,
    val visibleLocations: List<LocationWithDevices> = emptyList(),
    val allLocations: List<DeviceLocation> = emptyList(),
    val canCreate: Boolean = false,
    val canUpdate: Boolean = false,
    val canDelete: Boolean = false,
    val locationForm: LocationFormState? = null,
    val deviceForm: DeviceFormState? = null,
    val notices: List<Notice> = emptyList(),
    val detailsSessionRevision: Long? = null,
) {
    val editingLocationDevicesCount: Int
        get() {
            val editingId = locationForm?.locationId ?: return 0
            return overview?.devices?.count { it.locationId == editingId } ?: 0
        }
}
