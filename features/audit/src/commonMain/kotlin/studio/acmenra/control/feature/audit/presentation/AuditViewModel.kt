package studio.acmenra.control.feature.audit.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditEvent
import studio.acmenra.control.feature.audit.domain.AuditOption
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditPeriod
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.domain.AuditResult

data class AuditSearch(
    val term: String = "",
    val items: List<AuditOption> = emptyList(),
    val nextCursor: String? = null,
    val loading: Boolean = false,
    val failure: AuditResult.Failure? = null,
)

data class AuditState(
    val query: AuditQuery,
    val items: List<AuditEvent> = emptyList(),
    val nextCursor: String? = null,
    val hasAnyEvents: Boolean? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val failure: AuditResult.Failure? = null,
    val pageFailure: AuditResult.Failure? = null,
    val selectedId: String? = null,
    val details: AuditDetails? = null,
    val loadingDetails: Boolean = false,
    val detailFailure: Boolean = false,
    val forbidden: Boolean = false,
    val denial: AuditResult.Forbidden? = null,
    val searches: Map<AuditOptionKind, AuditSearch> = emptyMap(),
    val selectedOptions: Map<AuditOptionKind, List<AuditOption>> = emptyMap(),
)

class AuditViewModel(
    private val companyId: String,
    private val repository: AuditRepository,
    val calendar: AuditCalendar,
) : ViewModel() {
    private val initialQuery get() = AuditQuery(calendar.period())
    private val mutableState = MutableStateFlow(AuditState(initialQuery))
    val state = mutableState.asStateFlow()

    private var feedJob: Job? = null
    private var detailJob: Job? = null
    private val searchJobs = mutableMapOf<AuditOptionKind, Job>()
    private val knownOptions = mutableMapOf<AuditOptionKind, MutableMap<String, AuditOption>>()

    init {
        reload()
        search(AuditOptionKind.ACTIONS, "")
    }

    fun setPeriod(period: AuditPeriod) {
        val query = state.value.query.copy(period = period)
        if (query != state.value.query) reload(query, replace = true)
    }

    fun resetFilters() {
        mutableState.update { it.copy(selectedOptions = emptyMap()) }
        reload(initialQuery, replace = true)
    }

    fun applyOptions(
        kind: AuditOptionKind,
        ids: Set<String>,
    ) {
        val previous = state.value
        val query =
            when (kind) {
                AuditOptionKind.EMPLOYEES -> previous.query.copy(employeeIds = ids)
                AuditOptionKind.DEVICES -> previous.query.copy(deviceIds = ids)
                AuditOptionKind.ACTIONS -> previous.query.copy(actionCodes = ids)
            }
        if (query == previous.query || previous.forbidden) return
        val options = knownOptions[kind]?.values.orEmpty().toList()
        mutableState.update { it.copy(selectedOptions = it.selectedOptions + (kind to options.distinctById(ids))) }
        reload(query, replace = true)
    }

    fun reload() = reload(state.value.query, replace = false)

    private fun reload(
        query: AuditQuery,
        replace: Boolean,
    ) {
        if (state.value.forbidden) return
        feedJob?.cancel()
        detailJob?.cancel()
        mutableState.update {
            it.copy(
                query = query,
                items = if (replace) emptyList() else it.items,
                nextCursor = null,
                hasAnyEvents = if (replace) null else it.hasAnyEvents,
                loading = true,
                loadingMore = false,
                failure = null,
                pageFailure = null,
                details = if (replace) null else it.details,
                loadingDetails = it.selectedId != null,
                detailFailure = false,
            )
        }
        feedJob =
            viewModelScope.launch {
                val result = repository.events(companyId, query)
                ensureActive()
                when (result) {
                    is AuditResult.Success -> {
                        val page = result.data
                        mutableState.update {
                            it.copy(
                                items = page.items.distinctBy(AuditEvent::id),
                                nextCursor = page.nextCursor,
                                hasAnyEvents = page.hasAnyEvents,
                                loading = false,
                            )
                        }
                        val current = state.value
                        val selectedId = current.selectedId
                        if (selectedId != null && current.loadingDetails) {
                            val row = current.items.find { it.id == selectedId }
                            if (row != null && current.details?.event?.id == selectedId) {
                                mutableState.update { it.copy(loadingDetails = false) }
                            } else {
                                select(selectedId)
                            }
                        }
                    }
                    is AuditResult.Forbidden -> clearAccess(result)
                    is AuditResult.Failure -> mutableState.update { it.copy(loading = false, failure = result) }
                }
            }
    }

    fun more() {
        val current = state.value
        val cursor = current.nextCursor ?: return
        if (current.loading || current.loadingMore || current.forbidden) return
        if (current.pageFailure == AuditResult.Failure.INVALID_CURSOR) {
            reload()
            return
        }
        mutableState.update { it.copy(loadingMore = true, pageFailure = null) }
        feedJob =
            viewModelScope.launch {
                val result = repository.events(companyId, current.query, cursor)
                ensureActive()
                when (result) {
                    is AuditResult.Success ->
                        mutableState.update {
                            it.copy(
                                items = (it.items + result.data.items).distinctBy(AuditEvent::id),
                                nextCursor = result.data.nextCursor,
                                loadingMore = false,
                            )
                        }
                    is AuditResult.Forbidden -> clearAccess(result)
                    is AuditResult.Failure -> mutableState.update { it.copy(loadingMore = false, pageFailure = result) }
                }
            }
    }

    fun select(id: String) {
        val current = state.value
        if (current.forbidden) return
        detailJob?.cancel()
        mutableState.update {
            it.copy(
                selectedId = id,
                details = it.details?.takeIf { details -> details.event.id == id },
                loadingDetails = true,
                detailFailure = false,
            )
        }
        detailJob =
            viewModelScope.launch {
                val result = repository.details(companyId, current.query, id)
                ensureActive()
                when (result) {
                    is AuditResult.Success ->
                        mutableState.update {
                            it.copy(details = result.data, loadingDetails = false)
                        }
                    AuditResult.Failure.NOT_FOUND -> closeDetails()
                    is AuditResult.Forbidden -> clearAccess(result)
                    is AuditResult.Failure ->
                        mutableState.update {
                            it.copy(
                                loadingDetails = false,
                                detailFailure = true,
                            )
                        }
                }
            }
    }

    fun closeDetails() {
        detailJob?.cancel()
        mutableState.update {
            it.copy(selectedId = null, details = null, loadingDetails = false, detailFailure = false)
        }
    }

    fun search(
        kind: AuditOptionKind,
        term: String,
    ) {
        val current = state.value
        if (current.forbidden) return
        val normalized = term.trim()
        val previous = current.searches[kind]
        if (previous?.term == normalized && previous.failure == null) return
        searchJobs[kind]?.cancel()
        val search = AuditSearch(term = normalized, loading = true)
        updateSearch(kind, search)
        loadOptions(kind, search, cursor = null, debounce = normalized.isNotEmpty())
    }

    fun moreOptions(kind: AuditOptionKind) {
        val search = state.value.searches[kind] ?: return
        if (search.loading) return
        if (search.failure == AuditResult.Failure.INVALID_CURSOR) {
            val freshSearch = AuditSearch(term = search.term, loading = true)
            updateSearch(kind, freshSearch)
            loadOptions(kind, freshSearch, cursor = null, debounce = false)
        } else {
            val cursor = search.nextCursor ?: return
            updateSearch(kind, search.copy(loading = true, failure = null))
            loadOptions(kind, search, cursor, debounce = false)
        }
    }

    private fun loadOptions(
        kind: AuditOptionKind,
        search: AuditSearch,
        cursor: String?,
        debounce: Boolean,
    ) {
        searchJobs[kind] =
            viewModelScope.launch {
                if (debounce) delay(300)
                val result = repository.options(companyId, kind, search.term, cursor)
                ensureActive()
                when (result) {
                    is AuditResult.Success -> {
                        val page = result.data
                        val known = knownOptions.getOrPut(kind) { mutableMapOf() }
                        page.items.forEach { known[it.id] = it }
                        updateSearch(
                            kind,
                            search.copy(
                                items = (search.items + page.items).distinctBy(AuditOption::id),
                                nextCursor = page.nextCursor,
                                loading = false,
                                failure = null,
                            ),
                        )
                    }
                    is AuditResult.Forbidden -> clearAccess(result)
                    is AuditResult.Failure -> updateSearch(kind, search.copy(loading = false, failure = result))
                }
            }
    }

    private fun updateSearch(
        kind: AuditOptionKind,
        search: AuditSearch,
    ) {
        mutableState.update { it.copy(searches = it.searches + (kind to search)) }
    }

    fun clearAccess(denial: AuditResult.Forbidden? = null) {
        feedJob?.cancel()
        detailJob?.cancel()
        searchJobs.values.forEach(Job::cancel)
        searchJobs.clear()
        knownOptions.clear()
        mutableState.value = AuditState(initialQuery, loading = false, forbidden = true, denial = denial)
    }
}

private fun List<AuditOption>.distinctById(ids: Set<String>): List<AuditOption> =
    filter { it.id in ids }.distinctBy(AuditOption::id)
