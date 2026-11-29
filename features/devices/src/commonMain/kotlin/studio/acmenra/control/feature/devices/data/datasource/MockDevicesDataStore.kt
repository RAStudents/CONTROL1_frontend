package studio.acmenra.control.feature.devices.data.datasource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DevicesOverviewDto

class MockDevicesDataStore {
    private val mutex = Mutex()
    private var revision = 1L
    private var nextLocationSeq = 4
    private var nextDeviceSeq = 8

    private val locations =
        mutableListOf(
            DeviceLocationDto(id = "loc_workshop_1", name = "Цех 1 — Линия сборки"),
            DeviceLocationDto(id = "loc_warehouse", name = "Склад А"),
            DeviceLocationDto(id = "loc_gate", name = "КПП — Главный вход"),
        )

    private val devices =
        mutableListOf(
            DeviceItemDto(
                id = "dev_cam_01",
                locationId = "loc_workshop_1",
                externalId = "550e8400-e29b-41d4-a716-446655440001",
                name = "Камера 01 — Станок ЧПУ",
                status = "ONLINE_OK",
            ),
            DeviceItemDto(
                id = "dev_cam_02",
                locationId = "loc_workshop_1",
                externalId = "550e8400-e29b-41d4-a716-446655440002",
                name = "Камера 02 — Зона погрузки",
                status = "UNKNOWN",
            ),
            DeviceItemDto(
                id = "dev_cam_03",
                locationId = "loc_workshop_1",
                externalId = "550e8400-e29b-41d4-a716-446655440003",
                name = "Камера 03 — Главный проход",
                status = "ONLINE_OK",
            ),
            DeviceItemDto(
                id = "dev_cam_04",
                locationId = "loc_warehouse",
                externalId = "550e8400-e29b-41d4-a716-446655440004",
                name = "Камера 04 — Ворота приёмки",
                status = "ERROR",
            ),
            DeviceItemDto(
                id = "dev_cam_05",
                locationId = "loc_warehouse",
                externalId = "550e8400-e29b-41d4-a716-446655440005",
                name = "Камера 05 — Стеллажи A-D",
                status = "ONLINE_OK",
            ),
            DeviceItemDto(
                id = "dev_cam_06",
                locationId = "loc_gate",
                externalId = "550e8400-e29b-41d4-a716-446655440006",
                name = "Камера 06 — Шлагбаум",
                status = "ONLINE_OK",
            ),
            DeviceItemDto(
                id = "dev_cam_07",
                locationId = "loc_gate",
                externalId = "550e8400-e29b-41d4-a716-446655440007",
                name = "Камера 07 — Выходной контроль",
                status = "ONLINE_OK",
            ),
        )

    suspend fun getOverview(ifNoneMatch: String?): OverviewFetchResult =
        mutex.withLock {
            val currentEtag = "\"mock-devices-$revision\""
            if (ifNoneMatch != null && ifNoneMatch == currentEtag) {
                OverviewFetchResult.NotModified
            } else {
                OverviewFetchResult.Ok(
                    overview = DevicesOverviewDto(locations = locations.toList(), devices = devices.toList()),
                    etag = currentEtag,
                )
            }
        }

    suspend fun createLocation(name: String): Result<DeviceLocationDto> =
        mutex.withLock {
            if (locations.any { it.name.equals(name, ignoreCase = true) }) {
                return@withLock Result.failure(IllegalStateException("DUPLICATE_LOCATION"))
            }
            val created = DeviceLocationDto(id = "loc_${nextLocationSeq++}", name = name)
            locations += created
            revision++
            Result.success(created)
        }

    suspend fun updateLocation(
        locationId: String,
        name: String,
    ): Result<DeviceLocationDto> =
        mutex.withLock {
            val index = locations.indexOfFirst { it.id == locationId }
            if (index == -1) return@withLock Result.failure(NoSuchElementException("LOCATION_NOT_FOUND"))
            if (locations.any { it.id != locationId && it.name.equals(name, ignoreCase = true) }) {
                return@withLock Result.failure(IllegalStateException("DUPLICATE_LOCATION"))
            }
            val updated = locations[index].copy(name = name)
            locations[index] = updated
            revision++
            Result.success(updated)
        }

    suspend fun deleteLocation(locationId: String): Result<Unit> =
        mutex.withLock {
            val index = locations.indexOfFirst { it.id == locationId }
            if (index == -1) return@withLock Result.failure(NoSuchElementException("LOCATION_NOT_FOUND"))
            if (devices.any { it.locationId == locationId }) {
                return@withLock Result.failure(IllegalStateException("LOCATION_NOT_EMPTY"))
            }
            locations.removeAt(index)
            revision++
            Result.success(Unit)
        }

    suspend fun createDevice(
        locationId: String,
        externalId: String,
        name: String,
    ): Result<DeviceItemDto> =
        mutex.withLock {
            if (locations.none { it.id == locationId }) {
                return@withLock Result.failure(NoSuchElementException("LOCATION_NOT_FOUND"))
            }
            if (devices.any { it.locationId == locationId && it.externalId.equals(externalId, ignoreCase = true) }) {
                return@withLock Result.failure(IllegalStateException("DUPLICATE_DEVICE"))
            }
            val created =
                DeviceItemDto(
                    id = "dev_cam_${nextDeviceSeq++}",
                    locationId = locationId,
                    externalId = externalId,
                    name = name,
                    status = "UNKNOWN",
                )
            devices += created
            revision++
            Result.success(created)
        }

    suspend fun updateDevice(
        deviceId: String,
        locationId: String,
        externalId: String,
        name: String,
    ): Result<DeviceItemDto> =
        mutex.withLock {
            val index = devices.indexOfFirst { it.id == deviceId }
            if (index == -1) return@withLock Result.failure(NoSuchElementException("DEVICE_NOT_FOUND"))
            if (locations.none { it.id == locationId }) {
                return@withLock Result.failure(NoSuchElementException("LOCATION_NOT_FOUND"))
            }
            if (devices.any {
                    it.id != deviceId &&
                        it.locationId == locationId &&
                        it.externalId.equals(externalId, ignoreCase = true)
                }
            ) {
                return@withLock Result.failure(IllegalStateException("DUPLICATE_DEVICE"))
            }
            val updated =
                devices[index].copy(
                    locationId = locationId,
                    externalId = externalId,
                    name = name,
                )
            devices[index] = updated
            revision++
            Result.success(updated)
        }

    suspend fun deleteDevice(deviceId: String): Result<Unit> =
        mutex.withLock {
            val index = devices.indexOfFirst { it.id == deviceId }
            if (index == -1) return@withLock Result.failure(NoSuchElementException("DEVICE_NOT_FOUND"))
            devices.removeAt(index)
            revision++
            Result.success(Unit)
        }
}
