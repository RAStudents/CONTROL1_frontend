package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.UpdateLocationUseCase

class UpdateLocationUseCaseImpl(
    private val repository: DevicesRepository,
) : UpdateLocationUseCase {
    override suspend operator fun invoke(
        companyId: String,
        locationId: String,
        name: String,
    ): DevicesOperationResult<DeviceLocation> =
        repository.updateLocation(
            companyId = companyId,
            locationId = locationId,
            name = name.trim(),
        )
}
