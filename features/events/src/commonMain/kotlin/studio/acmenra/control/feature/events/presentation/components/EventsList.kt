package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_date_header_current_year
import studio.acmenra.control.core.ui.generated.resources.events_date_header_other_year
import studio.acmenra.control.core.ui.generated.resources.events_date_header_today
import studio.acmenra.control.core.ui.generated.resources.events_date_header_yesterday
import studio.acmenra.control.core.ui.generated.resources.events_list_end_reached
import studio.acmenra.control.core.ui.generated.resources.events_list_load_more
import studio.acmenra.control.core.ui.generated.resources.events_list_pagination_error
import studio.acmenra.control.core.ui.generated.resources.events_list_pagination_retry
import studio.acmenra.control.core.ui.generated.resources.events_offscreen_pill_accessibility_down
import studio.acmenra.control.core.ui.generated.resources.events_offscreen_pill_accessibility_up
import studio.acmenra.control.core.ui.generated.resources.events_offscreen_pill_count
import studio.acmenra.control.core.ui.generated.resources.events_offscreen_pill_plus_99
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_downward
import studio.acmenra.control.core.ui.notice.NoticeDefaults
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.events.domain.model.Event
import studio.acmenra.control.feature.events.domain.model.EventsInitialLoadError
import studio.acmenra.control.feature.events.domain.model.EventsPaginationError
import studio.acmenra.control.feature.events.domain.repository.EventsFeedDelta
import studio.acmenra.control.feature.events.domain.repository.HistoryRefreshResult
import studio.acmenra.control.feature.events.domain.repository.PendingNewerFlushResult
import studio.acmenra.control.feature.events.presentation.util.EventDateDisplayFormatter
import studio.acmenra.control.feature.events.presentation.util.EventsKeyboardNavigationHelper
import studio.acmenra.control.feature.events.presentation.util.EventsScrollAnchorHelper
import kotlin.time.Clock

private const val TOP_OFFSET_TOLERANCE_PX = 2

internal data class EventsScrollAnchor(
    val eventId: String,
    val offsetPx: Int,
    val feedScopeKey: String,
    val sessionGeneration: Long,
    val priorEventIds: List<String>,
)

internal class EventsListPresentationState(
    initialQueueState: OffscreenQueueState = OffscreenQueueState(),
    initialTrackerState: LiveEventTrackerState = LiveEventTrackerState(),
) {
    var queueState by mutableStateOf(initialQueueState)
    var trackerState by mutableStateOf(initialTrackerState)
    var activeFlushContext by mutableStateOf<PendingNewerFlushContext?>(null)
    var isJumpInFlight by mutableStateOf(false)
    var isAutoFlushSuppressedAtTop by mutableStateOf(false)
    var exitLifecycleVersion by mutableStateOf(0L)
    var preRefreshSnapshotId by mutableStateOf<String?>(null)
    var exitingIds by mutableStateOf<Set<String>>(emptySet())
    var exitingEvents: Map<String, ExitingEventRecord> = emptyMap()
    val exitingGenerations = mutableMapOf<String, Long>()
    var exitGenerationCounter by mutableStateOf(0L)
    var anchor by mutableStateOf<EventsScrollAnchor?>(null)
    var anchorEventId by mutableStateOf<String?>(null)
    var anchorOffsetPx by mutableStateOf(0)
    var priorSnapshotIds by mutableStateOf<List<String>>(emptyList())
    var previousEvents: List<Event> = emptyList()
    val animatedEventIds = mutableSetOf<String>()
    val completedEnterIds = mutableSetOf<String>()
    var liveEnterIds by mutableStateOf<Set<String>>(emptySet())
    var liveEnterCascadeIndices by mutableStateOf<Map<String, Int>>(emptyMap())
    var liveEnterBatchSize by mutableStateOf(0)
    var operationCounter by mutableStateOf(0L)
    var lastAutoRequestedCursor by mutableStateOf<String?>(null)
    var isAutoPaginationBlocked by mutableStateOf(false)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EventsList(
    events: List<Event>,
    selectedEventId: String?,
    pendingAckIds: Set<String>,
    canAcknowledge: Boolean,
    pendingNewerCount: Int,
    hasMore: Boolean,
    isLoadingNextPage: Boolean,
    onSelectEvent: (String?) -> Unit,
    onLoadNextPage: () -> Unit,
    onViewportAtTop: () -> Unit,
    modifier: Modifier = Modifier,
    businessTimeZone: TimeZone? = null,
    isCompact: Boolean = false,
    isViewerOpenInCompact: Boolean = false,
    pendingHistoryCount: Int = 0,
    requiresRefresh: Boolean = false,
    paginationError: EventsPaginationError? = null,
    onRefreshHistory: (() -> Unit)? = null,
    onOffscreenLiveEventsDetected: ((key: String) -> Unit)? = null,
    onAcknowledgeEvent: ((Event) -> Unit)? = null,
    timeZone: TimeZone? = businessTimeZone,
    listState: LazyListState = rememberLazyListState(),
    feedScopeKey: String = "",
    snapshotId: String? = null,
    liveCreatedIds: List<String> = emptyList(),
    liveRemovedIds: Set<String> = emptySet(),
    liveBatchId: Long = 0L,
    asOfSequence: Long = 0L,
    isInitialLoading: Boolean = false,
    initialLoadError: EventsInitialLoadError? = null,
    feedSessionGeneration: Long = 0L,
    feedRevision: Long = 0L,
    nextCursor: String? = null,
    pageGeneration: Long = 0L,
    pendingPresentationDeltas: List<EventsFeedDelta> = emptyList(),
    onFlushPendingNewer: (suspend (operationId: Long) -> PendingNewerFlushResult)? = null,
    onLiveDeltaRegistered: ((sessionGeneration: Long, batchId: Long) -> Unit)? = null,
    onRefreshPendingHistory: (suspend () -> HistoryRefreshResult)? = null,
    presentationState: EventsListPresentationState = remember(feedScopeKey) { EventsListPresentationState() },
) {
    val effectiveTimeZone = EventDateDisplayFormatter.resolveEffectiveTimeZone(businessTimeZone, timeZone)
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val motion = MaterialTheme.motionScheme

    // Delegated presentation state
    var queueState by presentationState::queueState
    var trackerState by presentationState::trackerState
    var activeFlushContext by presentationState::activeFlushContext
    var isJumpInFlight by presentationState::isJumpInFlight
    var isHistoryRefreshInFlight by remember { mutableStateOf(false) }
    var preRefreshSnapshotId by presentationState::preRefreshSnapshotId
    var anchorEventId by presentationState::anchorEventId
    var anchorOffsetPx by presentationState::anchorOffsetPx
    var priorSnapshotIds by presentationState::priorSnapshotIds
    val animatedEventIds = presentationState.animatedEventIds

    // Up-to-date state callbacks
    val currentEvents by rememberUpdatedState(events)
    val currentFeedScopeKey by rememberUpdatedState(feedScopeKey)
    val currentSnapshotId by rememberUpdatedState(snapshotId)
    val currentAsOfSequence by rememberUpdatedState(asOfSequence)
    val currentLiveBatchId by rememberUpdatedState(liveBatchId)
    val currentFeedRevision by rememberUpdatedState(feedRevision)
    val currentOnViewportAtTop by rememberUpdatedState(onViewportAtTop)
    val currentOnRefreshHistory by rememberUpdatedState(onRefreshHistory)
    val currentOnOffscreenLiveEventsDetected by rememberUpdatedState(onOffscreenLiveEventsDetected)
    val currentOnFlushPendingNewer by rememberUpdatedState(onFlushPendingNewer)
    val currentOnLiveDeltaRegistered by rememberUpdatedState(onLiveDeltaRegistered)
    val currentOnRefreshPendingHistory by rememberUpdatedState(onRefreshPendingHistory)
    val currentOnSelectEvent by rememberUpdatedState(onSelectEvent)
    val currentOnAcknowledgeEvent by rememberUpdatedState(onAcknowledgeEvent)
    val currentOnLoadNextPage by rememberUpdatedState(onLoadNextPage)

    var currentObservedFeedScopeKey by remember { mutableStateOf(feedScopeKey) }
    var currentObservedSessionGen by remember { mutableStateOf(feedSessionGeneration) }
    var currentObservedSnapshotId by remember { mutableStateOf(snapshotId) }

    // Reset when switching feed scope (filter/company)
    LaunchedEffect(feedScopeKey) {
        if (currentObservedFeedScopeKey != feedScopeKey) {
            currentObservedFeedScopeKey = feedScopeKey
            currentObservedSessionGen = feedSessionGeneration
            queueState = OffscreenQueueState()
            trackerState = LiveEventTrackerState()
            activeFlushContext = null
            isJumpInFlight = false
            presentationState.isAutoFlushSuppressedAtTop = false
            isHistoryRefreshInFlight = false
            preRefreshSnapshotId = null
            presentationState.exitingIds = emptySet()
            presentationState.exitingEvents = emptyMap()
            presentationState.exitGenerationCounter = 0L
            presentationState.exitLifecycleVersion++
            animatedEventIds.clear()
            presentationState.anchor = null
            anchorEventId = null
            anchorOffsetPx = 0
            priorSnapshotIds = emptyList()
            presentationState.lastAutoRequestedCursor = null
            presentationState.isAutoPaginationBlocked = false
            coroutineScope.launch { listState.scrollToItem(0, 0) }
        }
    }

    // Session generation changed within same feed scope: retain offscreen pending and in-flight exits
    LaunchedEffect(feedSessionGeneration) {
        if (currentObservedFeedScopeKey == feedScopeKey && currentObservedSessionGen != feedSessionGeneration) {
            currentObservedSessionGen = feedSessionGeneration
            trackerState = trackerState.onSessionGenerationChanged(feedSessionGeneration)
            queueState = queueState.replaceLiveTargets(trackerState.offscreenPendingIds)
        }
    }

    // Capture prior snapshot IDs on snapshotId update, but DO NOT clear queueState within same feedScope!
    LaunchedEffect(snapshotId) {
        if (currentObservedSnapshotId != snapshotId) {
            currentObservedSnapshotId = snapshotId
            priorSnapshotIds = currentEvents.map { it.id }
        }
    }

    // Register incoming live presentation deltas into trackerState
    LaunchedEffect(pendingPresentationDeltas, feedSessionGeneration) {
        if (pendingPresentationDeltas.isNotEmpty()) {
            var updatedTracker = trackerState
            for (delta in pendingPresentationDeltas) {
                val nextTracker =
                    LiveEventTrackerReducer.registerBatch(
                        state = updatedTracker,
                        delta = delta,
                        sessionGeneration = feedSessionGeneration,
                    )
                if (nextTracker !== updatedTracker) {
                    updatedTracker = nextTracker
                    currentOnLiveDeltaRegistered?.invoke(feedSessionGeneration, delta.batchId)
                }
            }
            if (updatedTracker != trackerState) {
                trackerState = updatedTracker
            }
        }
    }

    // Fallback registration if liveBatchId / liveCreatedIds are provided without pendingPresentationDeltas
    LaunchedEffect(liveBatchId, liveCreatedIds, liveRemovedIds, feedSessionGeneration) {
        if (pendingPresentationDeltas.isEmpty() &&
            liveBatchId > 0L &&
            liveBatchId > trackerState.lastRegisteredBatchId
        ) {
            val delta =
                EventsFeedDelta(
                    batchId = liveBatchId,
                    tenantSequence = currentAsOfSequence,
                    createdEventIds = liveCreatedIds,
                    removedEventIds = liveRemovedIds.toList(),
                )
            trackerState =
                LiveEventTrackerReducer.registerBatch(
                    state = trackerState,
                    delta = delta,
                    sessionGeneration = feedSessionGeneration,
                )
        }
    }

    // Synchronize PendingHistory with feed state
    LaunchedEffect(pendingHistoryCount, requiresRefresh, hasMore, snapshotId, initialLoadError) {
        if (!isHistoryRefreshInFlight ||
            (snapshotId != null && snapshotId != preRefreshSnapshotId) ||
            initialLoadError != null
        ) {
            isHistoryRefreshInFlight = false
            queueState =
                queueState.upsertPendingHistory(
                    count = pendingHistoryCount,
                    requiresRefresh = requiresRefresh,
                    hasMore = hasMore,
                )
        }
    }

    val eventPositions = remember(events) { events.mapIndexed { index, event -> event.id to index }.toMap() }
    val allFeedEventIds = eventPositions.keys
    // Capture the previous layout before LazyColumn receives the new item provider.
    val removedIds =
        remember(liveRemovedIds, pendingPresentationDeltas) {
            pendingPresentationDeltas.flatMapTo(liveRemovedIds.toMutableSet()) { it.removedEventIds }
        }
    val exits =
        remember(presentationState, events, removedIds) {
            val visibleKeys =
                if (removedIds.isEmpty()) {
                    emptyList()
                } else {
                    listState.layoutInfo.visibleItemsInfo.mapNotNull {
                        it.key as? String
                    }
                }
            mutableStateMapOf<String, ExitingEventRecord>().apply {
                putAll(
                    retainVisibleRemovals(
                        previousEvents = presentationState.previousEvents,
                        activeIds = allFeedEventIds,
                        removedIds = removedIds,
                        visibleKeys = visibleKeys,
                        existing = presentationState.exitingEvents,
                        generation = liveBatchId,
                    ),
                )
            }
        }
    val exitRecords = exits.toMap()
    val exitingIds = exitRecords.keys
    SideEffect {
        presentationState.previousEvents = events
        presentationState.exitingEvents = exitRecords
        presentationState.exitingIds = exitingIds
    }
    val awaitingLayoutIds =
        remember(trackerState.entries) {
            trackerState.entries.filter { it.phase == LiveEventPhase.AWAITING_LAYOUT }.map { it.eventId }
        }

    // Displayed events: merges active feed events with retained exiting events
    val displayedEvents =
        remember(events, exitRecords) {
            mergeExitingEvents(events, exitRecords)
        }

    // Group events by date
    val groupedEvents =
        remember(displayedEvents, effectiveTimeZone) {
            displayedEvents
                .distinctBy { it.id }
                .groupBy { it.occurredAt.toLocalDateTime(effectiveTimeZone).date }
        }

    // Event ID to LazyColumn item index mapping
    val eventIdToLazyIndex =
        remember(groupedEvents) {
            val map = mutableMapOf<String, Int>()
            var currentIndex = 0
            groupedEvents.forEach { (_, dayEvents) ->
                currentIndex++ // sticky date header
                dayEvents.forEach { event ->
                    map[event.id] = currentIndex
                    currentIndex++
                }
            }
            map
        }

    // Top position detection
    val isAtTopState =
        remember(listState) {
            derivedStateOf {
                listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset in 0..TOP_OFFSET_TOLERANCE_PX
            }
        }

    // Viewport geometry and safe offsets for real visibility intersection
    val density = LocalDensity.current
    val stickyHeaderHeightPx = with(density) { AmberDimens.EventsStickyDateHeight.roundToPx() }
    val topGapPx = with(density) { AmberDimens.ListGap.roundToPx() }
    val safeTopOffset = stickyHeaderHeightPx + topGapPx
    val navBarHeightPx = with(density) { AmberDimens.NavBarHeight.roundToPx() }
    val footerPaddingPx = with(density) { AmberDimens.EventsListFooterPadding.roundToPx() }
    val bottomGapPx = with(density) { AmberDimens.ListGap.roundToPx() }
    val minVisibleCardHeightPx = with(density) { AmberDimens.EventsMinVisibleCardHeight.roundToPx() }

    val viewportSnapshot by remember(
        listState,
        eventIdToLazyIndex,
        allFeedEventIds,
        currentFeedScopeKey,
        feedSessionGeneration,
        currentFeedRevision,
        isCompact,
        safeTopOffset,
        navBarHeightPx,
        footerPaddingPx,
        bottomGapPx,
        minVisibleCardHeightPx,
        awaitingLayoutIds,
    ) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val bottomPaddingPx =
                if (layoutInfo.afterContentPadding > 0) {
                    layoutInfo.afterContentPadding
                } else {
                    if (isCompact) navBarHeightPx else footerPaddingPx
                }
            val safeBottomOffset = layoutInfo.viewportEndOffset - bottomPaddingPx - bottomGapPx
            computeViewportSnapshot(
                feedScopeKey = currentFeedScopeKey,
                sessionGeneration = feedSessionGeneration,
                feedRevision = currentFeedRevision,
                listState = listState,
                awaitingLayoutIds = awaitingLayoutIds,
                eventIdToLazyIndex = eventIdToLazyIndex,
                allFeedEventIds = allFeedEventIds,
                safeTopOffset = safeTopOffset,
                safeBottomOffset = safeBottomOffset,
                minVisibleCardHeightPx = minVisibleCardHeightPx,
            )
        }
    }

    val actuallyVisibleEventKeys = viewportSnapshot.actuallyVisibleEventIds
    val expandingInViewportKeys = viewportSnapshot.partiallyVisibleEventIds

    // Lazy indices for head direction calculation
    val minMaxVisibleEventLazyIndices =
        remember(listState, allFeedEventIds) {
            derivedStateOf {
                val eventItems =
                    listState.layoutInfo.visibleItemsInfo.filter { item ->
                        val k = item.key as? String
                        k != null && k in allFeedEventIds
                    }
                val min = eventItems.minOfOrNull { it.index }
                val max = eventItems.maxOfOrNull { it.index }
                min to max
            }
        }

    val visibleEventKeys =
        remember(listState, allFeedEventIds) {
            derivedStateOf {
                listState.layoutInfo.visibleItemsInfo
                    .mapNotNull { it.key as? String }
                    .filter { it in allFeedEventIds }
                    .toSet()
            }
        }

    val (minIdx, maxIdx) = minMaxVisibleEventLazyIndices.value

    val navigationCoordinator =
        remember(listState, coroutineScope, feedScopeKey, feedSessionGeneration) {
            EventsNavigationCoordinator(coroutineScope, listState)
        }
    DisposableEffect(navigationCoordinator) {
        onDispose { navigationCoordinator.cancel() }
    }

    // Reconcile trackerState after each layout pass using actuallyVisibleEventKeys
    LaunchedEffect(viewportSnapshot, events, trackerState.lastRegisteredBatchId) {
        val reconciledTracker =
            LiveEventTrackerReducer.reconcileAfterLayout(
                state = trackerState,
                actuallyVisibleKeys = viewportSnapshot.actuallyVisibleEventIds,
                expandingInViewportIds = viewportSnapshot.partiallyVisibleEventIds,
                layoutVisibleKeys = viewportSnapshot.layoutVisibleEventIds,
                confirmedOffscreenIds = viewportSnapshot.confirmedOffscreenIds,
            )
        if (reconciledTracker != trackerState) {
            trackerState = reconciledTracker
        }
    }

    // Synchronize offscreen pending live events directly to queueState
    LaunchedEffect(trackerState.offscreenPendingIds) {
        val offscreenIds = trackerState.offscreenPendingIds
        queueState = queueState.replaceLiveTargets(offscreenIds)
        if (offscreenIds.isNotEmpty()) {
            val joined = offscreenIds.joinToString("_")
            val key = "live_offscreen_${currentFeedScopeKey}_${currentAsOfSequence}_${offscreenIds.size}_$joined"
            currentOnOffscreenLiveEventsDetected?.invoke(key)
        }
    }

    val onExitAnimationFinished by rememberUpdatedState<(String, Long) -> Unit> { id, generation ->
        if (exits[id]?.generation == generation) exits.remove(id)
    }

    // Lazy rows can leave composition mid-animation. Release their retained records as well.
    exitingIds.forEach { id ->
        val generation = exits[id]?.generation
        LaunchedEffect(id, generation) {
            if (generation != null) {
                kotlinx.coroutines.delay(600L)
                onExitAnimationFinished(id, generation)
            }
        }
    }

    // Scroll anchoring
    LaunchedEffect(listState, allFeedEventIds) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress,
            )
        }.collect { (_, _, isScrolling) ->
            if (!isScrolling) {
                val firstVisible =
                    listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                        val k = item.key as? String
                        k != null && k in allFeedEventIds
                    }
                if (firstVisible != null) {
                    val id = firstVisible.key as String
                    presentationState.anchor =
                        EventsScrollAnchor(
                            eventId = id,
                            offsetPx = firstVisible.offset,
                            feedScopeKey = currentFeedScopeKey,
                            sessionGeneration = feedSessionGeneration,
                            priorEventIds = currentEvents.map { it.id },
                        )
                    anchorEventId = id
                    anchorOffsetPx = firstVisible.offset
                }
            }
        }
    }

    LaunchedEffect(events, eventIdToLazyIndex) {
        val currentAnchor = presentationState.anchor
        val anchorId = currentAnchor?.eventId ?: anchorEventId
        if (!isAtTopState.value &&
            !listState.isScrollInProgress &&
            anchorId != null &&
            !eventIdToLazyIndex.containsKey(anchorId)
        ) {
            val priorIds = currentAnchor?.priorEventIds ?: priorSnapshotIds
            val resolvedIdx =
                EventsScrollAnchorHelper.resolveFallbackIndex(
                    anchorId = anchorId,
                    priorSnapshotIds = priorIds,
                    currentIdToLazyIndex = eventIdToLazyIndex,
                )
            val offset = currentAnchor?.offsetPx ?: anchorOffsetPx
            val scrollOffset = EventsScrollAnchorHelper.calculateScrollOffset(offset)
            if (resolvedIdx >= 0) {
                listState.requestScrollToItem(
                    index = resolvedIdx,
                    scrollOffset = if (resolvedIdx == 0) 0 else scrollOffset,
                )
            }
        }
    }

    // Prune loaded queue targets that become visible in layout snapshot
    LaunchedEffect(visibleEventKeys.value) {
        if (visibleEventKeys.value.isNotEmpty()) {
            queueState = queueState.removeLoadedAll(visibleEventKeys.value)
        }
    }

    // Head target and direction resolution
    val headResolutionState =
        remember(queueState, eventIdToLazyIndex, minIdx, maxIdx, allFeedEventIds, actuallyVisibleEventKeys) {
            derivedStateOf {
                queueState.resolveHeadTarget(
                    minVisibleEventLazyIndex = minIdx,
                    maxVisibleEventLazyIndex = maxIdx,
                    eventIdToLazyIndex = eventIdToLazyIndex,
                    allFeedEventIds = allFeedEventIds,
                    actuallyVisibleIds = actuallyVisibleEventKeys,
                )
            }
        }

    val (cleanedQueue, headResolution) = headResolutionState.value
    LaunchedEffect(cleanedQueue) {
        if (cleanedQueue != queueState) {
            queueState = cleanedQueue
        }
    }

    // Flush State Machine
    val startPendingNewerFlush: (Boolean) -> Unit = { scrollToTop ->
        if (activeFlushContext == null) {
            val opId = ++presentationState.operationCounter
            val marker =
                queueState.entries
                    .filterIsInstance<OffscreenQueueEntry.PendingNewerAtTop>()
                    .firstOrNull()
            val expectedIds = marker?.eventIds ?: emptyList()
            val capturedCount = queueState.pendingNewerMarkerCount

            activeFlushContext =
                PendingNewerFlushContext(
                    operationId = opId,
                    phase =
                        if (scrollToTop) {
                            PendingNewerFlushPhase.SCROLLING_TO_TOP
                        } else {
                            PendingNewerFlushPhase.DISPATCHING_FLUSH
                        },
                    capturedCount = capturedCount,
                    feedScopeKey = currentFeedScopeKey,
                    capturedEventIds = expectedIds,
                    preFlushEventIds = currentEvents.map { it.id }.toSet(),
                )
            isJumpInFlight = true

            coroutineScope.launch {
                try {
                    // 1. SCROLL_TO_TOP
                    if (scrollToTop) {
                        listState.animateScrollToItem(0, 0)
                        snapshotFlow {
                            listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset <= TOP_OFFSET_TOLERANCE_PX &&
                                !listState.isScrollInProgress
                        }.filter { it }.first()
                    }

                    // 2. DISPATCH_FLUSH
                    activeFlushContext = activeFlushContext?.copy(phase = PendingNewerFlushPhase.DISPATCHING_FLUSH)

                    val flushResult =
                        currentOnFlushPendingNewer?.invoke(opId)
                            ?: run {
                                currentOnViewportAtTop()
                                PendingNewerFlushResult.Completed(
                                    batchId = 0L,
                                    snapshotId = currentSnapshotId,
                                    feedRevision = currentFeedRevision,
                                    materializedEventIds = expectedIds,
                                    createdEventIds = expectedIds,
                                )
                            }

                    when (flushResult) {
                        is PendingNewerFlushResult.Rejected,
                        is PendingNewerFlushResult.OutcomeUnknown,
                        -> {
                            // Rejection or timeout preserves marker in queue, leaves pending items untouched
                            return@launch
                        }
                        is PendingNewerFlushResult.NoPendingEvents -> {
                            queueState = queueState.clearPendingNewerMarker()
                        }
                        is PendingNewerFlushResult.Completed -> {
                            // 3. AWAIT_MATERIALIZATION
                            activeFlushContext =
                                activeFlushContext?.copy(
                                    phase = PendingNewerFlushPhase.AWAITING_MATERIALIZATION,
                                    expectedBatchId = flushResult.batchId,
                                    expectedSnapshotId = flushResult.snapshotId,
                                    result = flushResult,
                                )

                            if (flushResult.feedRevision > 0L) {
                                snapshotFlow { currentFeedRevision >= flushResult.feedRevision }
                                    .filter { it }
                                    .first()
                            }

                            // 4. AWAIT_LAYOUT
                            activeFlushContext =
                                activeFlushContext?.copy(phase = PendingNewerFlushPhase.AWAITING_LAYOUT)
                            val idsToAwait =
                                (flushResult.createdEventIds.ifEmpty { flushResult.materializedEventIds })
                                    .toSet()
                            if (idsToAwait.isNotEmpty()) {
                                withTimeoutOrNull(1000L) {
                                    snapshotFlow {
                                        val visibleKeys =
                                            listState.layoutInfo.visibleItemsInfo
                                                .mapNotNull { it.key as? String }
                                                .toSet()
                                        !listState.isScrollInProgress &&
                                            (
                                                idsToAwait.any { it in visibleKeys } ||
                                                    idsToAwait.none { id -> currentEvents.any { it.id == id } }
                                            )
                                    }.filter { it }.first()
                                }
                            }

                            // 5. RECONCILING
                            activeFlushContext = activeFlushContext?.copy(phase = PendingNewerFlushPhase.RECONCILING)
                            val currentVisibleKeys =
                                listState.layoutInfo.visibleItemsInfo
                                    .mapNotNull { it.key as? String }
                                    .filter { it in allFeedEventIds }
                                    .toSet()

                            queueState =
                                queueState.reconcilePendingNewer(
                                    materializedIds =
                                        flushResult.createdEventIds.ifEmpty {
                                            flushResult.materializedEventIds
                                        },
                                    currentlyVisibleIds = currentVisibleKeys,
                                    remainingCreatedIds = flushResult.remainingPendingEventIds,
                                    remainingCreatedCount = flushResult.remainingPendingCount,
                                )
                        }
                    }
                } finally {
                    presentationState.isAutoFlushSuppressedAtTop = false
                    if (activeFlushContext?.operationId == opId) {
                        activeFlushContext = null
                    }
                    isJumpInFlight = false
                }
            }
        }
    }

    // Top observer: when user scrolls to top, trigger flush
    LaunchedEffect(listState) {
        snapshotFlow { isAtTopState.value }
            .distinctUntilChanged()
            .collect { atTop ->
                if (atTop) {
                    if (queueState.hasPendingNewerMarker &&
                        activeFlushContext == null &&
                        !presentationState.isAutoFlushSuppressedAtTop
                    ) {
                        startPendingNewerFlush(false)
                    } else {
                        currentOnViewportAtTop()
                    }
                }
            }
    }

    // Handle incoming pendingNewerCount updates
    LaunchedEffect(pendingNewerCount, isAtTopState.value, activeFlushContext == null) {
        val isCurrentlyAtTop = isAtTopState.value
        if (activeFlushContext == null) {
            if (pendingNewerCount > 0) {
                if (isCurrentlyAtTop &&
                    !presentationState.isAutoFlushSuppressedAtTop
                ) {
                    startPendingNewerFlush(false)
                } else if (!isCurrentlyAtTop) {
                    val wasAlreadyMarker = queueState.hasPendingNewerMarker
                    queueState = queueState.upsertPendingNewer(count = pendingNewerCount)
                    if (!wasAlreadyMarker) {
                        val batchKey = "pending_newer_${currentFeedScopeKey}_${currentAsOfSequence}_$pendingNewerCount"
                        currentOnOffscreenLiveEventsDetected?.invoke(batchKey)
                    }
                }
            } else if (pendingNewerCount == 0) {
                queueState = queueState.upsertPendingNewer(count = 0)
            }
        }
    }

    // Keep repeated key presses relative to the latest selection before the next recomposition.
    var keyboardSelectionId by remember(feedScopeKey, selectedEventId) { mutableStateOf(selectedEventId) }
    val openEvent: (Event) -> Unit = { event ->
        navigationCoordinator.cancel()
        val newId = event.id.takeUnless { !isCompact && it == keyboardSelectionId }
        keyboardSelectionId = newId
        onSelectEvent(newId)
    }

    // Automatic pagination guarded by cursor gate
    val shouldLoadMore by remember(
        hasMore,
        isLoadingNextPage,
        paginationError,
        isInitialLoading,
        events,
        nextCursor,
        presentationState.isAutoPaginationBlocked,
        listState,
        allFeedEventIds,
    ) {
        derivedStateOf {
            if (!hasMore ||
                isLoadingNextPage ||
                paginationError != null ||
                isInitialLoading ||
                events.isEmpty() ||
                presentationState.isAutoPaginationBlocked ||
                (nextCursor != null && presentationState.lastAutoRequestedCursor == nextCursor)
            ) {
                false
            } else {
                val lastVisibleEventId =
                    listState.layoutInfo.visibleItemsInfo
                        .mapNotNull { it.key as? String }
                        .lastOrNull { it in allFeedEventIds }
                val lastEventIndex =
                    if (lastVisibleEventId != null) {
                        eventPositions[lastVisibleEventId] ?: -1
                    } else {
                        -1
                    }
                if (lastEventIndex != -1) {
                    val remainingEvents = events.size - 1 - lastEventIndex
                    remainingEvents <= 5
                } else {
                    false
                }
            }
        }
    }

    LaunchedEffect(nextCursor, pageGeneration) {
        presentationState.isAutoPaginationBlocked = false
    }

    val paginationRequestKey =
        remember(events.size, hasMore, isLoadingNextPage, nextCursor) {
            "${events.size}_${hasMore}_${isLoadingNextPage}_$nextCursor"
        }
    LaunchedEffect(shouldLoadMore, paginationRequestKey) {
        if (shouldLoadMore) {
            presentationState.lastAutoRequestedCursor = nextCursor
            presentationState.isAutoPaginationBlocked = true
            onLoadNextPage()
        }
    }

    val getSafeViewportBounds: () -> ViewportBounds = {
        val layoutInfo = listState.layoutInfo
        val bottomPaddingPx =
            if (layoutInfo.afterContentPadding > 0) {
                layoutInfo.afterContentPadding
            } else {
                if (isCompact) navBarHeightPx else footerPaddingPx
            }
        ViewportBounds(
            top = safeTopOffset,
            bottom = layoutInfo.viewportEndOffset - bottomPaddingPx - bottomGapPx,
        )
    }

    val currentEventIdToLazyIndex by rememberUpdatedState(eventIdToLazyIndex)
    val currentAllFeedEventIds by rememberUpdatedState(allFeedEventIds)
    val currentSafeViewportBounds by rememberUpdatedState(getSafeViewportBounds)
    val navigateToEvent: (String, Boolean) -> Unit = { eventId, isOffscreenJump ->
        navigationCoordinator.navigateToEvent(
            eventId = eventId,
            isOffscreenJump = isOffscreenJump,
            getLazyIndex = { currentEventIdToLazyIndex[eventId]?.takeIf { eventId in currentAllFeedEventIds } },
            getSafeViewport = { currentSafeViewportBounds() },
        )
    }

    val handleKeyEvent: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { keyEvent ->
        EventsKeyboardNavigationHelper.handleNavigationKey(
            key = keyEvent.key,
            isCtrlPressed = keyEvent.isCtrlPressed,
            isAltPressed = keyEvent.isAltPressed,
            isMetaPressed = keyEvent.isMetaPressed,
            isShiftPressed = keyEvent.isShiftPressed,
            isKeyDown = keyEvent.type == KeyEventType.KeyDown,
            events = events,
            selectedEventId = keyboardSelectionId,
            isCompact = isCompact,
            onSelectEvent = { newId ->
                keyboardSelectionId = newId
                onSelectEvent(newId)
                if (newId == null) {
                    navigationCoordinator.cancel()
                } else {
                    navigateToEvent(newId, false)
                }
            },
        )
    }

    val eventIdToActiveGroupIndex =
        remember(groupedEvents, exitingIds) {
            val map = HashMap<String, Int>()
            groupedEvents.forEach { (_, eventsOnDate) ->
                val active = eventsOnDate.filter { it.id !in exitingIds }
                active.forEachIndexed { index, event ->
                    map[event.id] = index
                }
            }
            map
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent(handleKeyEvent),
    ) {
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(navigationCoordinator) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val hasVerticalDelta = event.changes.any { it.scrollDelta.y != 0f }
                                if (event.type == PointerEventType.Scroll && hasVerticalDelta) {
                                    navigationCoordinator.cancel()
                                }
                            }
                        }
                    },
            contentPadding =
                PaddingValues(
                    bottom = if (isCompact) AmberDimens.NavBarHeight else AmberDimens.EventsListFooterPadding,
                ),
        ) {
            groupedEvents.forEach { (date, eventsOnDate) ->
                stickyHeader(key = "date-group-${date.toEpochDays()}") {
                    DateGroupHeader(
                        date = date,
                        timeZone = effectiveTimeZone,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .zIndex(2f),
                    )
                }

                val activeEventsOnDate = eventsOnDate.filter { it.id !in exitingIds }

                itemsIndexed(
                    items = eventsOnDate,
                    key = { _, item -> item.id },
                ) { _, event ->
                    val isExiting = event.id in exitingIds
                    val activeIdx = eventIdToActiveGroupIndex[event.id] ?: -1

                    val isVisuallySelected =
                        if (isCompact) {
                            isViewerOpenInCompact && event.id == selectedEventId
                        } else {
                            event.id == selectedEventId
                        }

                    val isPrevSelected =
                        activeIdx > 0 &&
                            (
                                if (isCompact) {
                                    isViewerOpenInCompact && activeEventsOnDate[activeIdx - 1].id == selectedEventId
                                } else {
                                    activeEventsOnDate[activeIdx - 1].id == selectedEventId
                                }
                            )

                    val isNextSelected =
                        activeIdx != -1 &&
                            activeIdx < activeEventsOnDate.lastIndex &&
                            (
                                if (isCompact) {
                                    isViewerOpenInCompact && activeEventsOnDate[activeIdx + 1].id == selectedEventId
                                } else {
                                    activeEventsOnDate[activeIdx + 1].id == selectedEventId
                                }
                            )

                    val hasGluedAbove = activeIdx > 0 && !isVisuallySelected && !isPrevSelected
                    val hasGluedBelow =
                        activeIdx != -1 &&
                            activeIdx < activeEventsOnDate.lastIndex &&
                            !isVisuallySelected &&
                            !isNextSelected

                    val targetTopGap =
                        if (activeIdx == 0) {
                            AmberDimens.EventsDaySectionSpacing
                        } else if (isVisuallySelected || isPrevSelected) {
                            AmberDimens.EventsSelectedListGap
                        } else {
                            AmberDimens.ListGap
                        }

                    val trackerEntry = trackerState.entries.firstOrNull { it.eventId == event.id }
                    val isLiveCandidate =
                        trackerEntry != null &&
                            (
                                trackerEntry.phase == LiveEventPhase.AWAITING_LAYOUT ||
                                    trackerEntry.phase == LiveEventPhase.ENTERING
                            )
                    val shouldAnimateEnter = isLiveCandidate && event.id !in animatedEventIds
                    val cascadeIndex = trackerEntry?.batchOrder ?: 0
                    val cascadeDelay = minOf(cascadeIndex * 40, 160)

                    val fastSpatial: FiniteAnimationSpec<IntOffset> =
                        if (cascadeDelay > 0) {
                            tween(durationMillis = 250, delayMillis = cascadeDelay, easing = FastOutSlowInEasing)
                        } else {
                            motion.fastSpatialSpec()
                        }
                    val fastEffects: FiniteAnimationSpec<Float> =
                        if (cascadeDelay > 0) {
                            tween(durationMillis = 150, delayMillis = cascadeDelay, easing = FastOutSlowInEasing)
                        } else {
                            motion.fastEffectsSpec()
                        }

                    val enterTransition =
                        if (!shouldAnimateEnter) {
                            EnterTransition.None
                        } else {
                            slideInVertically(animationSpec = fastSpatial) { -it } +
                                fadeIn(animationSpec = fastEffects) +
                                scaleIn(
                                    initialScale = NoticeDefaults.EnterScale,
                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                    animationSpec = motion.fastSpatialSpec(),
                                ) +
                                expandVertically(
                                    expandFrom = Alignment.Top,
                                    initialHeight = { 1 },
                                    animationSpec = motion.fastSpatialSpec(),
                                )
                        }

                    val exitTransition =
                        fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            shrinkVertically(animationSpec = motion.fastSpatialSpec())

                    val transitionState =
                        remember(event.id) {
                            MutableTransitionState(initialState = !shouldAnimateEnter).apply {
                                targetState = true
                            }
                        }

                    if (isExiting) {
                        transitionState.targetState = false
                    } else if (!transitionState.targetState) {
                        transitionState.targetState = true
                    }

                    LaunchedEffect(transitionState, trackerEntry?.batchId, trackerEntry?.sessionGeneration) {
                        snapshotFlow { transitionState.isIdle && transitionState.currentState }
                            .filter { it }
                            .first()
                        animatedEventIds.add(event.id)
                        val isVisible = event.id in actuallyVisibleEventKeys
                        if (trackerEntry != null && trackerEntry.phase == LiveEventPhase.ENTERING) {
                            trackerState =
                                LiveEventTrackerReducer.enterAnimationFinished(
                                    state = trackerState,
                                    eventId = event.id,
                                    batchId = trackerEntry.batchId,
                                    isCurrentlyVisible = isVisible,
                                    sessionGeneration = trackerEntry.sessionGeneration,
                                )
                        }
                    }

                    val exitGen = exits[event.id]?.generation ?: 0L
                    LaunchedEffect(isExiting, transitionState, exitGen) {
                        if (isExiting) {
                            withTimeoutOrNull(600L) {
                                snapshotFlow { transitionState.isIdle && !transitionState.currentState }
                                    .filter { it }
                                    .first()
                            }
                            onExitAnimationFinished(event.id, exitGen)
                        }
                    }

                    AnimatedVisibility(
                        visibleState = transitionState,
                        enter = enterTransition,
                        exit = exitTransition,
                        // Keep the live transition inside the row's measured bounds.
                        modifier = Modifier.clipToBounds(),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = targetTopGap),
                        ) {
                            EventCard(
                                event = event,
                                isVisuallySelected = isVisuallySelected,
                                isPendingAck = event.id in pendingAckIds,
                                businessTimeZone = effectiveTimeZone,
                                hasGluedAbove = hasGluedAbove,
                                hasGluedBelow = hasGluedBelow,
                                shape = if (isExiting) RoundedCornerShape(AmberCorners.ExtraLarge) else null,
                                canAcknowledge = canAcknowledge,
                                onAcknowledge = { onAcknowledgeEvent?.invoke(event) },
                                onClick = { openEvent(event) },
                            )
                        }
                    }
                }
            }

            // Infinite Scroll Footer
            if (isLoadingNextPage) {
                item(key = "pagination-footer") {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(AmberDimens.CardPadding),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AmberDimens.ListIcon),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                        Text(
                            text = stringResource(Res.string.events_list_load_more),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (paginationError != null) {
                item(key = "pagination-footer") {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(AmberDimens.CardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.events_list_pagination_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.height(AmberDimens.GapSmall))
                        TextButton(
                            onClick = {
                                presentationState.isAutoPaginationBlocked = false
                                presentationState.lastAutoRequestedCursor = null
                                onLoadNextPage()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        ) {
                            Text(text = stringResource(Res.string.events_list_pagination_retry))
                        }
                    }
                }
            } else if (!hasMore && events.isNotEmpty()) {
                item(key = "pagination-footer") {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = AmberDimens.EventsListFooterPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.events_list_end_reached),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        val isPillBusy =
            isJumpInFlight ||
                navigationCoordinator.isJumpInProgress ||
                isHistoryRefreshInFlight ||
                activeFlushContext != null
        val (pillStatus, displayDirection, directionalCount) =
            remember(headResolution, isPillBusy) {
                when {
                    isPillBusy -> {
                        val count =
                            when (headResolution) {
                                is OffscreenHeadResolution.Ready -> headResolution.directionalCount
                                is OffscreenHeadResolution.AwaitingLayout -> headResolution.pendingCount
                                else -> 1
                            }
                        Triple(OffscreenPillStatus.IN_FLIGHT, OffscreenDirection.UP, count)
                    }
                    headResolution is OffscreenHeadResolution.Ready -> {
                        val dir =
                            when (val t = headResolution.target) {
                                is OffscreenJumpTarget.LoadedEvent -> t.direction
                                is OffscreenJumpTarget.PendingNewerAtTop -> t.direction
                                is OffscreenJumpTarget.PendingHistoryRefresh -> OffscreenDirection.DOWN
                            }
                        Triple(OffscreenPillStatus.READY, dir, headResolution.directionalCount)
                    }
                    headResolution is OffscreenHeadResolution.AwaitingLayout -> {
                        Triple(
                            OffscreenPillStatus.AWAITING_LAYOUT,
                            headResolution.fallbackDirection,
                            headResolution.pendingCount,
                        )
                    }
                    else -> {
                        Triple(OffscreenPillStatus.HIDDEN, OffscreenDirection.UP, 0)
                    }
                }
            }

        val isPillVisible = pillStatus != OffscreenPillStatus.HIDDEN

        AnimatedVisibility(
            visible = isPillVisible,
            enter =
                slideInVertically(animationSpec = motion.fastSpatialSpec()) { -it } +
                    fadeIn(animationSpec = motion.fastEffectsSpec()),
            exit =
                slideOutVertically(animationSpec = motion.fastSpatialSpec()) { -it } +
                    fadeOut(animationSpec = motion.fastEffectsSpec()),
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(3f)
                    .padding(top = AmberDimens.EventsOffscreenPillElevation),
        ) {
            val arrowRotation by animateFloatAsState(
                targetValue = if (displayDirection == OffscreenDirection.UP) 180f else 0f,
                animationSpec = motion.fastSpatialSpec(),
                label = "pill-arrow-rotation",
            )

            // Strictly identical count for both visual text and accessibility description
            val countText =
                if (directionalCount > 99) {
                    stringResource(Res.string.events_offscreen_pill_plus_99)
                } else {
                    stringResource(Res.string.events_offscreen_pill_count, directionalCount)
                }

            val accessibilityLabel =
                if (displayDirection == OffscreenDirection.UP) {
                    stringResource(Res.string.events_offscreen_pill_accessibility_up, directionalCount)
                } else {
                    stringResource(Res.string.events_offscreen_pill_accessibility_down, directionalCount)
                }

            Surface(
                shape = RoundedCornerShape(AmberCorners.ExtraLarge),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = AmberDimens.EventsOffscreenPillElevation,
                modifier =
                    Modifier
                        .height(AmberDimens.EventsOffscreenPillHeight)
                        .clip(RoundedCornerShape(AmberCorners.ExtraLarge))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isPillBusy) return@clickable
                                when (headResolution) {
                                    is OffscreenHeadResolution.Ready -> {
                                        when (val target = headResolution.target) {
                                            is OffscreenJumpTarget.LoadedEvent -> {
                                                navigateToEvent(target.eventId, true)
                                            }
                                            is OffscreenJumpTarget.PendingNewerAtTop -> {
                                                presentationState.isAutoFlushSuppressedAtTop = true
                                                startPendingNewerFlush(true)
                                            }
                                            is OffscreenJumpTarget.PendingHistoryRefresh -> {
                                                if (isHistoryRefreshInFlight) return@clickable
                                                isHistoryRefreshInFlight = true
                                                preRefreshSnapshotId = currentSnapshotId
                                                coroutineScope.launch {
                                                    try {
                                                        val refreshHistoryFn = currentOnRefreshPendingHistory
                                                        if (refreshHistoryFn != null) {
                                                            refreshHistoryFn()
                                                        } else {
                                                            currentOnRefreshHistory?.invoke()
                                                        }
                                                    } finally {
                                                        isHistoryRefreshInFlight = false
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    is OffscreenHeadResolution.AwaitingLayout -> {
                                        navigateToEvent(headResolution.targetEventId, true)
                                    }
                                    OffscreenHeadResolution.Empty -> Unit
                                }
                            },
                        ).semantics { contentDescription = accessibilityLabel },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = AmberDimens.GapSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(modifier = Modifier.width(AmberDimens.EventsGapTiny))
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_downward),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(AmberDimens.EventsSmallIcon)
                                .rotate(arrowRotation),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateGroupHeader(
    date: LocalDate,
    timeZone: TimeZone?,
    modifier: Modifier = Modifier,
) {
    val dateText: String =
        if (timeZone != null) {
            val today =
                Clock.System
                    .now()
                    .toLocalDateTime(timeZone)
                    .date
            val monthRes = EventDateDisplayFormatter.monthGenitiveStringResource(date.month.number)
            val monthName = stringResource(monthRes)

            val todayPattern = stringResource(Res.string.events_date_header_today)
            val yesterdayPattern = stringResource(Res.string.events_date_header_yesterday)
            val currentYearPattern = stringResource(Res.string.events_date_header_current_year)
            val otherYearPattern = stringResource(Res.string.events_date_header_other_year)

            EventDateDisplayFormatter.formatEventDayHeader(
                date = date,
                today = today,
                monthName = monthName,
                todayPattern = todayPattern,
                yesterdayPattern = yesterdayPattern,
                currentYearPattern = currentYearPattern,
                otherYearPattern = otherYearPattern,
            )
        } else {
            val d = date.day.toString().padStart(2, '0')
            val m =
                date.month.number
                    .toString()
                    .padStart(2, '0')
            "$d.$m.${date.year}"
        }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(AmberDimens.EventsStickyDateHeight),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = AmberDimens.ScreenMargin),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(end = AmberDimens.EventsStickyDatePillReservedWidth),
            )
        }
    }
}
