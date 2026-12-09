package studio.acmenra.control.feature.devices.domain.model

enum class DeviceStatus(
    val priority: Int,
) {
    ERROR(0),
    WARNING(1),
    UNKNOWN(2),
    ONLINE_OK(3),
}

data class DeviceLocation(
    val id: String,
    val name: String,
)

data class DeviceItem(
    val id: String,
    val locationId: String,
    val externalId: String,
    val name: String,
    val status: DeviceStatus,
) {
    val compositeId: String
        get() = "$locationId:$externalId"
}

data class DevicesOverview(
    val locations: List<DeviceLocation>,
    val devices: List<DeviceItem>,
)

sealed interface DevicesOperationError {
    data class PermissionDenied(
        val message: String? = null,
    ) : DevicesOperationError

    data class NotFound(
        val message: String? = null,
    ) : DevicesOperationError

    data class Conflict(
        val errorCode: String? = null,
        val message: String? = null,
    ) : DevicesOperationError

    data class ValidationError(
        val message: String? = null,
        val invalidFields: List<String> = emptyList(),
    ) : DevicesOperationError

    data class Locked(
        val message: String? = null,
    ) : DevicesOperationError

    data class Network(
        val message: String? = null,
    ) : DevicesOperationError

    data class Unknown(
        val message: String? = null,
    ) : DevicesOperationError
}

sealed interface DevicesOperationResult<out T> {
    data class Success<T>(
        val data: T,
    ) : DevicesOperationResult<T>

    data class Failure(
        val error: DevicesOperationError,
    ) : DevicesOperationResult<Nothing>
}
