package studio.acmenra.control.feature.devices.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import studio.acmenra.control.core.ui.components.ObserveScreenVisibility
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.devices_add_device_cd
import studio.acmenra.control.core.ui.generated.resources.devices_add_location_cd
import studio.acmenra.control.core.ui.generated.resources.devices_edit_device_cd
import studio.acmenra.control.core.ui.generated.resources.devices_edit_location_cd
import studio.acmenra.control.core.ui.generated.resources.devices_empty_company
import studio.acmenra.control.core.ui.generated.resources.devices_empty_location
import studio.acmenra.control.core.ui.generated.resources.devices_empty_search
import studio.acmenra.control.core.ui.generated.resources.devices_error_load
import studio.acmenra.control.core.ui.generated.resources.devices_id_prefix
import studio.acmenra.control.core.ui.generated.resources.devices_retry
import studio.acmenra.control.core.ui.generated.resources.devices_search_clear
import studio.acmenra.control.core.ui.generated.resources.devices_search_placeholder
import studio.acmenra.control.core.ui.generated.resources.devices_status_warning
import studio.acmenra.control.core.ui.generated.resources.devices_title
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_check_circle
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_edit
import studio.acmenra.control.core.ui.generated.resources.ic_error
import studio.acmenra.control.core.ui.generated.resources.ic_question_mark
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.ic_warning
import studio.acmenra.control.core.ui.notice.ConsumeNotices
import studio.acmenra.control.core.ui.theme.AmberBreakpoints
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.devices.data.DeviceHistoryRepository
import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DeviceStatus
import studio.acmenra.control.feature.devices.domain.model.LocationWithDevices
import studio.acmenra.control.feature.devices.presentation.platform.rememberClipboardCopier

@Composable
fun DevicesRouteContent(
    companyId: String,
    viewModel: DevicesViewModel =
        koinViewModel(
            key = "devices_$companyId",
            parameters = { parametersOf(companyId) },
        ),
    detailsRepository: DeviceHistoryRepository? = viewModel.detailsRepository,
) {
    val state by viewModel.uiState.collectAsState()
    val copyToClipboard = rememberClipboardCopier()
    val scope = rememberCoroutineScope()

    ObserveScreenVisibility(onVisibilityChanged = viewModel::onScreenActiveChanged)
    ConsumeNotices(notices = state.notices, onConsumed = viewModel::onNoticeConsumed)

    ProvideTopBar(
        title = stringResource(Res.string.devices_title),
        actions = {
            if (state.canCreate) {
                IconButton(onClick = viewModel::openAddLocation) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add),
                        contentDescription = stringResource(Res.string.devices_add_location_cd),
                    )
                }
            }
        },
    )

    val detailsSession = state.detailsSessionRevision
    val openDetails: ((DeviceItem) -> Unit)? =
        if (detailsRepository != null && detailsSession != null && state.companyId == companyId) {
            key(companyId, detailsSession, detailsRepository) {
                var selectedId by remember { mutableStateOf<String?>(null) }
                val device = selectedId?.let { id -> state.overview?.devices?.find { it.id == id } }
                if (device != null) {
                    key(device.id) {
                        DeviceHistoryDialog(companyId, device, detailsRepository, onDismiss = { selectedId = null })
                    }
                }
                val select: (DeviceItem) -> Unit = { selectedId = it.id }
                select
            }
        } else {
            null
        }

    val copyDeviceId: (DeviceItem) -> Unit = { device ->
        val compositeId = device.compositeId
        scope.launch {
            val success = copyToClipboard(compositeId)
            viewModel.onDeviceCardCopied(compositeId, success)
        }
    }

    DevicesScreen(
        state = state,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onRetryLoad = viewModel::loadInitial,
        onAddDevice = viewModel::openAddDevice,
        onEditLocation = viewModel::openEditLocation,
        onEditDevice = viewModel::openEditDevice,
        onDeviceClick = openDetails ?: copyDeviceId,
    )

    state.locationForm?.let { form ->
        LocationFormDialog(
            form = form,
            devicesCount = state.editingLocationDevicesCount,
            canDelete = state.canDelete,
            onNameChanged = viewModel::updateLocationFormName,
            onDismiss = viewModel::dismissLocationForm,
            onSubmit = viewModel::submitLocationForm,
            onRequestDelete = viewModel::requestDeleteLocationConfirmation,
            onCancelDelete = viewModel::cancelDeleteLocationConfirmation,
            onConfirmDelete = viewModel::confirmDeleteLocation,
        )
    }

    state.deviceForm?.let { form ->
        DeviceFormDialog(
            form = form,
            locations = state.allLocations,
            canDelete = state.canDelete,
            onNameChanged = viewModel::updateDeviceFormName,
            onExternalIdChanged = viewModel::updateDeviceFormExternalId,
            onLocationSelected = viewModel::updateDeviceFormLocation,
            onDismiss = viewModel::dismissDeviceForm,
            onSubmit = viewModel::submitDeviceForm,
            onRequestDelete = viewModel::requestDeleteDeviceConfirmation,
            onCancelDelete = viewModel::cancelDeleteDeviceConfirmation,
            onConfirmDelete = viewModel::confirmDeleteDevice,
        )
    }
}

@Composable
internal fun DevicesScreen(
    state: DevicesUiState,
    onSearchQueryChanged: (String) -> Unit,
    onRetryLoad: () -> Unit,
    onAddDevice: (String) -> Unit,
    onEditLocation: (DeviceLocation) -> Unit,
    onEditDevice: (DeviceItem) -> Unit,
    onDeviceClick: (DeviceItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChanged,
            modifier =
                Modifier
                    .padding(horizontal = AmberDimens.ScreenMargin, vertical = AmberDimens.GapMedium)
                    .widthIn(max = AmberDimens.DialogMaxWidth)
                    .fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.devices_search_placeholder)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_search),
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.devices_search_clear),
                        )
                    }
                }
            },
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
        )

        when {
            state.isLoading && state.overview == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.initialLoadError && state.overview == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                    ) {
                        Text(
                            text = stringResource(Res.string.devices_error_load),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onRetryLoad) {
                            Text(stringResource(Res.string.devices_retry))
                        }
                    }
                }
            }

            state.visibleLocations.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text =
                            stringResource(
                                if (state.searchQuery.isBlank()) {
                                    Res.string.devices_empty_company
                                } else {
                                    Res.string.devices_empty_search
                                },
                            ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val twoColumns = maxWidth >= AmberBreakpoints.DevicesTwoColumnMinWidth
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                horizontal = AmberDimens.ScreenMargin,
                                vertical = AmberDimens.GapSmall,
                            ),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                    ) {
                        items(
                            items = state.visibleLocations,
                            key = { it.location.id },
                        ) { item ->
                            LocationCard(
                                item = item,
                                twoColumns = twoColumns,
                                canCreate = state.canCreate,
                                canUpdate = state.canUpdate,
                                onAddDevice = { onAddDevice(item.location.id) },
                                onEditLocation = { onEditLocation(item.location) },
                                onEditDevice = onEditDevice,
                                onDeviceClick = onDeviceClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationCard(
    item: LocationWithDevices,
    twoColumns: Boolean,
    canCreate: Boolean,
    canUpdate: Boolean,
    onAddDevice: () -> Unit,
    onEditLocation: () -> Unit,
    onEditDevice: (DeviceItem) -> Unit,
    onDeviceClick: (DeviceItem) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AmberCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(AmberDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                Text(
                    text = item.location.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (canCreate) {
                    IconButton(onClick = onAddDevice) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = stringResource(Res.string.devices_add_device_cd),
                        )
                    }
                }
                if (canUpdate) {
                    IconButton(onClick = onEditLocation) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_edit),
                            contentDescription = stringResource(Res.string.devices_edit_location_cd),
                        )
                    }
                }
            }

            if (item.devices.isEmpty()) {
                Text(
                    text = stringResource(Res.string.devices_empty_location),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (twoColumns) {
                // Row-major distribution into 2 columns without nested LazyVerticalGrid
                val leftColumn = item.devices.filterIndexed { index, _ -> index % 2 == 0 }
                val rightColumn = item.devices.filterIndexed { index, _ -> index % 2 == 1 }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                    verticalAlignment = Alignment.Top,
                ) {
                    DeviceColumn(
                        devices = leftColumn,
                        canUpdate = canUpdate,
                        onEditDevice = onEditDevice,
                        onDeviceClick = onDeviceClick,
                        modifier = Modifier.weight(1f),
                    )
                    if (rightColumn.isNotEmpty()) {
                        DeviceColumn(
                            devices = rightColumn,
                            canUpdate = canUpdate,
                            onEditDevice = onEditDevice,
                            onDeviceClick = onDeviceClick,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                DeviceColumn(
                    devices = item.devices,
                    canUpdate = canUpdate,
                    onEditDevice = onEditDevice,
                    onDeviceClick = onDeviceClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DeviceColumn(
    devices: List<DeviceItem>,
    canUpdate: Boolean,
    onEditDevice: (DeviceItem) -> Unit,
    onDeviceClick: (DeviceItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.ListGap),
    ) {
        devices.forEachIndexed { index, device ->
            val shape = segmentedItemShape(index = index, total = devices.size)
            DeviceCard(
                device = device,
                shape = shape,
                canUpdate = canUpdate,
                onClick = { onDeviceClick(device) },
                onEditClick = { onEditDevice(device) },
            )
        }
    }
}

private fun segmentedItemShape(
    index: Int,
    total: Int,
): RoundedCornerShape {
    val outer = AmberCorners.ExtraLarge
    val inner = AmberCorners.Small
    return when {
        total <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == total - 1 ->
            RoundedCornerShape(
                topStart = inner,
                topEnd = inner,
                bottomStart = outer,
                bottomEnd = outer,
            )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
private fun DeviceCard(
    device: DeviceItem,
    shape: RoundedCornerShape,
    canUpdate: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val visual = deviceStatusVisual(device.status)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClick = onClick),
        shape = shape,
        color = visual.containerColor,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.GapSmall + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(AmberDimens.ListIconCircle)
                        .background(color = visual.badgeColor, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(visual.iconRes),
                    contentDescription = visual.contentDescription,
                    tint = visual.badgeIconTint,
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = visual.contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.devices_id_prefix, device.compositeId),
                    style = MaterialTheme.typography.bodySmall,
                    color = visual.contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (canUpdate) {
                IconButton(onClick = onEditClick) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = stringResource(Res.string.devices_edit_device_cd),
                        tint = visual.contentColor,
                    )
                }
            }
        }
    }
}

private data class DeviceStatusVisual(
    val containerColor: Color,
    val contentColor: Color,
    val badgeColor: Color,
    val badgeIconTint: Color,
    val iconRes: DrawableResource,
    val contentDescription: String? = null,
)

@Composable
private fun deviceStatusVisual(status: DeviceStatus): DeviceStatusVisual =
    when (status) {
        DeviceStatus.ONLINE_OK ->
            DeviceStatusVisual(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                badgeIconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                iconRes = Res.drawable.ic_check_circle,
            )

        DeviceStatus.WARNING ->
            DeviceStatusVisual(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                badgeColor = MaterialTheme.colorScheme.primary,
                badgeIconTint = MaterialTheme.colorScheme.onPrimary,
                iconRes = Res.drawable.ic_warning,
                contentDescription = stringResource(Res.string.devices_status_warning),
            )

        DeviceStatus.UNKNOWN ->
            DeviceStatusVisual(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                badgeIconTint = MaterialTheme.colorScheme.onSurface,
                iconRes = Res.drawable.ic_question_mark,
            )

        DeviceStatus.ERROR ->
            DeviceStatusVisual(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                badgeColor = MaterialTheme.colorScheme.error,
                badgeIconTint = MaterialTheme.colorScheme.onError,
                iconRes = Res.drawable.ic_error,
            )
    }
