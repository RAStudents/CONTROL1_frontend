package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.DeleteDeviceUseCase

class DeleteDeviceUseCaseImpl(
    private val repository: DevicesRepository,
) : DeleteDeviceUseCase {
    override suspend operator fun invoke(
        companyId: String,
        deviceId: String,
    ): DevicesOperationResult<Unit> =
        repository.deleteDevice(
            companyId = companyId,
            deviceId = deviceId,
        )
}
