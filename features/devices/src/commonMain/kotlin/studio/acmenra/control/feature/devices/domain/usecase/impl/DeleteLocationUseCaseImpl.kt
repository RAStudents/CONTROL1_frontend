package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.DeleteLocationUseCase

class DeleteLocationUseCaseImpl(
    private val repository: DevicesRepository,
) : DeleteLocationUseCase {
    override suspend operator fun invoke(
        companyId: String,
        locationId: String,
    ): DevicesOperationResult<Unit> =
        repository.deleteLocation(
            companyId = companyId,
            locationId = locationId,
        )
}
