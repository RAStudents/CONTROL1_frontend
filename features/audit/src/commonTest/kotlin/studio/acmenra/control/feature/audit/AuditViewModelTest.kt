package studio.acmenra.control.feature.audit

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditEvent
import studio.acmenra.control.feature.audit.domain.AuditOption
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditOptions
import studio.acmenra.control.feature.audit.domain.AuditPage
import studio.acmenra.control.feature.audit.domain.AuditPeriodPreset
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.domain.AuditResult
import studio.acmenra.control.feature.audit.presentation.AuditViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AuditViewModelTest {
    @Test
    fun retriesSameCursorDeduplicatesAndRestartsAfterExpiredCursor() =
        withModel { model, repository ->
            repository.page("next") { AuditResult.Failure.UNAVAILABLE }
            repository.page("next") { successPage(row("same-time-2"), row("same-time-1"), next = "expired") }
            repository.page("expired") { AuditResult.Failure.INVALID_CURSOR }
            repository.page(null) { successPage(row("new")) }

            repeat(4) {
                model.more()
                runCurrent()
            }

            assertEquals(listOf(null, "next", "next", "expired", null), repository.cursors)
            assertEquals(
                listOf("new"),
                model.state.value.items
                    .map(AuditEvent::id),
            )
        }

    @Test
    fun newFiltersCancelPendingPageAndSeparateEmptyStates() =
        withModel { model, repository ->
            val delayed = CompletableDeferred<AuditResult<AuditPage>>()
            repository.page("next") { delayed.await() }
            repository.page(null) { AuditResult.Success(AuditPage(emptyList(), null, true)) }
            repository.page(null) { AuditResult.Success(AuditPage(emptyList(), null, false)) }

            model.more()
            runCurrent()
            model.setPeriod(model.calendar.period(AuditPeriodPreset.YESTERDAY))
            runCurrent()
            delayed.complete(successPage(row("late")))
            runCurrent()
            assertTrue(
                model.state.value.items
                    .isEmpty(),
            )
            assertEquals(true, model.state.value.hasAnyEvents)
            model.resetFilters()
            runCurrent()
            assertEquals(false, model.state.value.hasAnyEvents)
        }

    @Test
    fun confirmsOffpageDetailsAndClosesWhenOutsideNewFilters() =
        withModel { model, repository ->
            repository.details = { AuditResult.Success(AuditDetails(row(it), null, "details", emptyList())) }
            model.select("same-time-2")
            runCurrent()
            repository.page(null) { successPage(row("newer")) }
            model.reload()
            runCurrent()
            assertEquals(
                "same-time-2",
                model.state.value.details
                    ?.event
                    ?.id,
            )

            repository.page(null) { successPage(row("other")) }
            repository.details = { AuditResult.Failure.NOT_FOUND }
            model.setPeriod(model.calendar.period(AuditPeriodPreset.YESTERDAY))
            runCurrent()
            assertNull(model.state.value.selectedId)
            assertNull(model.state.value.details)
        }

    @Test
    fun detailRetryAndRevocationIgnoreLateResults() =
        withModel { model, repository ->
            repository.details = { AuditResult.Failure.UNAVAILABLE }
            model.select("same-time-2")
            runCurrent()
            assertTrue(model.state.value.detailFailure)
            val delayed = CompletableDeferred<AuditResult<AuditDetails>>()
            repository.details = { delayed.await() }
            model.select("same-time-2")
            runCurrent()
            model.clearAccess()
            delayed.complete(AuditResult.Success(AuditDetails(row("same-time-2"), null, "late", emptyList())))
            runCurrent()
            assertTrue(model.state.value.forbidden)
            assertTrue(
                model.state.value.items
                    .isEmpty(),
            )
            assertNull(model.state.value.details)
        }

    @Test
    fun changingSearchPreservesSelectionAfterExpiredCursorAndSameNames() =
        withModel { model, repository ->
            val kind = AuditOptionKind.EMPLOYEES
            val delayed = CompletableDeferred<AuditResult<AuditOptions>>()
            repository.options = { term, cursor ->
                when {
                    term == "slow" -> delayed.await()
                    cursor != null -> AuditResult.Failure.INVALID_CURSOR
                    term == "second" -> AuditResult.Success(AuditOptions(listOf(option("2")), "cursor"))
                    else -> AuditResult.Success(AuditOptions(listOf(option("1"), option("2")), null))
                }
            }
            model.search(kind, "slow")
            advanceTimeBy(300)
            runCurrent()
            model.search(kind, "name")
            advanceTimeBy(300)
            runCurrent()
            delayed.complete(AuditResult.Success(AuditOptions(listOf(option("late")), null)))
            assertEquals(
                listOf("1", "2"),
                model.state.value.searches[kind]
                    ?.items
                    ?.map(AuditOption::id),
            )
            repository.page(null) { successPage(row("same-time-2")) }
            model.applyOptions(kind, setOf("1"))
            runCurrent()
            model.search(kind, "second")
            advanceTimeBy(300)
            runCurrent()
            model.moreOptions(kind)
            runCurrent()
            assertEquals(
                AuditResult.Failure.INVALID_CURSOR,
                model.state.value.searches[kind]
                    ?.failure,
            )
            model.moreOptions(kind)
            runCurrent()
            assertEquals(setOf("1"), model.state.value.query.employeeIds)
            assertEquals(
                "1",
                model.state.value.selectedOptions[kind]
                    ?.single()
                    ?.id,
            )
            assertFalse(
                model.state.value.searches
                    .getValue(kind)
                    .loading,
            )
        }

    @Test
    fun newCompanyDoesNotReuseOptionsOrLateSearchFromPreviousCompany() =
        withModel { oldModel, oldRepository ->
            val kind = AuditOptionKind.EMPLOYEES
            val delayed = CompletableDeferred<AuditResult<AuditOptions>>()
            oldRepository.options = { _, _ -> delayed.await() }
            oldModel.search(kind, "old company search")
            advanceTimeBy(300)
            runCurrent()

            oldModel.clearAccess()
            val newRepository = TestRepository(expectedCompany = "company-B")
            newRepository.page(null) { successPage(row("company-B-event")) }
            newRepository.options =
                { _, _ -> AuditResult.Success(AuditOptions(listOf(option("company-B-user")), null)) }
            val newModel = AuditViewModel("company-B", newRepository, AuditCalendar(TimeZone.UTC))
            try {
                newModel.search(kind, "")
                delayed.complete(AuditResult.Success(AuditOptions(listOf(option("company-A-user")), null)))
                runCurrent()
                assertTrue(
                    oldModel.state.value.searches
                        .isEmpty(),
                )
                assertEquals(
                    "company-B-user",
                    newModel.state.value.searches
                        .getValue(kind)
                        .items
                        .single()
                        .id,
                )
            } finally {
                newModel.clearAccess()
            }
        }

    private fun withModel(block: suspend TestScope.(AuditViewModel, TestRepository) -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val repository = TestRepository()
            repository.page(null) { successPage(row("same-time-2"), next = "next") }
            val model = AuditViewModel("company", repository, AuditCalendar(TimeZone.UTC))
            try {
                runCurrent()
                block(model, repository)
            } finally {
                model.clearAccess()
                Dispatchers.resetMain()
            }
        }

    private class TestRepository(
        private val expectedCompany: String = "company",
    ) : AuditRepository {
        val cursors = mutableListOf<String?>()
        private val pages = ArrayDeque<Pair<String?, suspend () -> AuditResult<AuditPage>>>()
        var details: suspend (String) -> AuditResult<AuditDetails> = { AuditResult.Failure.NOT_FOUND }
        var options: suspend (String, String?) -> AuditResult<AuditOptions> =
            { _, _ -> AuditResult.Success(AuditOptions(emptyList(), null)) }

        fun page(
            cursor: String?,
            value: suspend () -> AuditResult<AuditPage>,
        ) {
            pages.addLast(cursor to value)
        }

        override suspend fun events(
            companyId: String,
            query: AuditQuery,
            cursor: String?,
        ): AuditResult<AuditPage> {
            assertEquals(expectedCompany, companyId)
            cursors.add(cursor)
            val (expectedCursor, result) = pages.removeFirst()
            assertEquals(expectedCursor, cursor)
            return result()
        }

        override suspend fun details(
            companyId: String,
            query: AuditQuery,
            eventId: String,
        ) = details(eventId)

        override suspend fun options(
            companyId: String,
            kind: AuditOptionKind,
            query: String,
            cursor: String?,
        ) = options(query, cursor)
    }

    private companion object {
        fun row(id: String) = AuditEvent(id, Instant.parse("2026-12-11T00:00:00Z"), "ACTION", null, null, null)

        fun successPage(
            vararg rows: AuditEvent,
            next: String? = null,
        ) = AuditResult.Success(AuditPage(rows.toList(), next, true))

        fun option(id: String) = AuditOption(id, "Одно имя", null, null)
    }
}
