package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface UpdateLocationUseCase {
    suspend operator fun invoke(
        companyId: String,
        locationId: String,
        name: String,
    ): DevicesOperationResult<DeviceLocation>
}
