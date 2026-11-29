package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview

interface GetDevicesOverviewUseCase {
    suspend operator fun invoke(
        companyId: String,
        forceRefresh: Boolean = false,
    ): DevicesOperationResult<DevicesOverview>
}
