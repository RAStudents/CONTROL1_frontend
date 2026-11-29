package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.CreateLocationUseCase

class CreateLocationUseCaseImpl(
    private val repository: DevicesRepository,
) : CreateLocationUseCase {
    override suspend operator fun invoke(
        companyId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceLocation> =
        repository.createLocation(
            companyId = companyId,
            name = name.trim(),
            idempotencyKey = idempotencyKey,
        )
}
