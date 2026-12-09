package studio.acmenra.control.feature.devices.data.mapper

import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DevicesOverviewDto
import studio.acmenra.control.feature.devices.domain.model.DeviceStatus
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DevicesDtoMapperTest {
    @Test
    fun `maps overview dto and unknown status safely to UNKNOWN`() {
        val dto =
            DevicesOverviewDto(
                locations = listOf(DeviceLocationDto("loc_1", "Цех 1")),
                devices =
                    listOf(
                        DeviceItemDto("dev_1", "loc_1", "uuid-1", "Камера 1", "ONLINE_OK"),
                        DeviceItemDto("dev_2", "loc_1", "uuid-2", "Камера 2", "ERROR"),
                        DeviceItemDto("dev_3", "loc_1", "uuid-3", "Камера 3", "WARNING"),
                        DeviceItemDto("dev_4", "loc_1", "uuid-4", "Камера 4", "FUTURE_STATUS"),
                    ),
            )

        val domain = DevicesDtoMapper.toDomain(dto)
        assertEquals(1, domain.locations.size)
        assertEquals(DeviceStatus.ONLINE_OK, domain.devices[0].status)
        assertEquals(DeviceStatus.ERROR, domain.devices[1].status)
        assertEquals(DeviceStatus.WARNING, domain.devices[2].status)
        assertEquals(DeviceStatus.UNKNOWN, domain.devices[3].status)
        assertEquals("loc_1:uuid-1", domain.devices[0].compositeId)
    }

    @Test
    fun `maps http error envelopes to domain operation errors`() {
        val conflict =
            DevicesDtoMapper.toOperationError(
                NetworkError.Http(
                    statusCode = 409,
                    errorBody = """{"error_code":"LOCATION_NOT_EMPTY","message":"Есть устройства"}""",
                ),
            )
        assertIs<DevicesOperationError.Conflict>(conflict)
        assertEquals("LOCATION_NOT_EMPTY", conflict.errorCode)
        assertEquals("Есть устройства", conflict.message)

        val validation =
            DevicesDtoMapper.toOperationError(
                NetworkError.Http(
                    statusCode = 422,
                    errorBody = """{"error_code":"VALIDATION_ERROR","invalid_fields":["external_id"]}""",
                ),
            )
        assertIs<DevicesOperationError.ValidationError>(validation)
        assertEquals(listOf("external_id"), validation.invalidFields)

        assertIs<DevicesOperationError.PermissionDenied>(
            DevicesDtoMapper.toOperationError(NetworkError.Http(403)),
        )
        assertIs<DevicesOperationError.NotFound>(
            DevicesDtoMapper.toOperationError(NetworkError.Http(404)),
        )
        assertIs<DevicesOperationError.Locked>(
            DevicesDtoMapper.toOperationError(NetworkError.Http(423)),
        )
        assertIs<DevicesOperationError.Network>(
            DevicesDtoMapper.toOperationError(NetworkError.Connectivity("offline")),
        )
    }
}
