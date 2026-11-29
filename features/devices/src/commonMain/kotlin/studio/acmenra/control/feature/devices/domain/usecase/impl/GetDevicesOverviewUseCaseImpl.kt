package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.GetDevicesOverviewUseCase

class GetDevicesOverviewUseCaseImpl(
    private val repository: DevicesRepository,
) : GetDevicesOverviewUseCase {
    override suspend operator fun invoke(
        companyId: String,
        forceRefresh: Boolean,
    ): DevicesOperationResult<DevicesOverview> =
        repository.getOverview(companyId = companyId, forceRefresh = forceRefresh)
}
