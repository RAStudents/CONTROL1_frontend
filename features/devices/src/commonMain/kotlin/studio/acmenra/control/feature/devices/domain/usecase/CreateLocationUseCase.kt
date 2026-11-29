package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface CreateLocationUseCase {
    suspend operator fun invoke(
        companyId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceLocation>
}
