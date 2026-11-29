package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface DeleteLocationUseCase {
    suspend operator fun invoke(
        companyId: String,
        locationId: String,
    ): DevicesOperationResult<Unit>
}
