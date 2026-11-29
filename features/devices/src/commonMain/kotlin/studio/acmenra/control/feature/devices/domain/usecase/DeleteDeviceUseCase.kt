package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface DeleteDeviceUseCase {
    suspend operator fun invoke(
        companyId: String,
        deviceId: String,
    ): DevicesOperationResult<Unit>
}
