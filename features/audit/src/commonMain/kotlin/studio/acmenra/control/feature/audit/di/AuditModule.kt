package studio.acmenra.control.feature.audit.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.access.domain.AccessInvalidationCoordinator
import studio.acmenra.control.core.ui.time.ensureTimezoneDatabaseInitialized
import studio.acmenra.control.feature.audit.data.KtorAuditRepository
import studio.acmenra.control.feature.audit.data.MockAuditRepository
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.presentation.AuditViewModel

fun createAuditModule(useMock: Boolean = false) =
    module {
        single {
            ensureTimezoneDatabaseInitialized()
            AuditCalendar()
        }
        single<AuditRepository> {
            if (useMock) {
                MockAuditRepository(calendar = get())
            } else {
                val invalidation = get<AccessInvalidationCoordinator>()
                KtorAuditRepository(
                    client = get(named("api")),
                    calendar = get(),
                    revalidate = invalidation::beginAuditRevalidation,
                )
            }
        }
        viewModel { (companyId: String) -> AuditViewModel(companyId, repository = get(), calendar = get()) }
    }
