package studio.acmenra.control.feature.devices.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.devices_action_add
import studio.acmenra.control.core.ui.generated.resources.devices_action_cancel
import studio.acmenra.control.core.ui.generated.resources.devices_action_delete
import studio.acmenra.control.core.ui.generated.resources.devices_action_save
import studio.acmenra.control.core.ui.generated.resources.devices_delete_blocked_non_empty
import studio.acmenra.control.core.ui.generated.resources.devices_delete_confirm_device
import studio.acmenra.control.core.ui.generated.resources.devices_delete_confirm_location
import studio.acmenra.control.core.ui.generated.resources.devices_dialog_add_device
import studio.acmenra.control.core.ui.generated.resources.devices_dialog_add_location
import studio.acmenra.control.core.ui.generated.resources.devices_dialog_edit_device
import studio.acmenra.control.core.ui.generated.resources.devices_dialog_edit_location
import studio.acmenra.control.core.ui.generated.resources.devices_field_camera_uuid
import studio.acmenra.control.core.ui.generated.resources.devices_field_device_name
import studio.acmenra.control.core.ui.generated.resources.devices_field_location_name
import studio.acmenra.control.core.ui.generated.resources.devices_field_location_search
import studio.acmenra.control.core.ui.generated.resources.devices_field_location_select
import studio.acmenra.control.core.ui.generated.resources.ic_company
import studio.acmenra.control.core.ui.generated.resources.ic_delete
import studio.acmenra.control.core.ui.generated.resources.ic_nav_devices
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation

@Composable
internal fun LocationFormDialog(
    form: LocationFormState,
    devicesCount: Int,
    canDelete: Boolean,
    onNameChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    if (form.confirmDelete) {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(Res.string.devices_action_delete)) },
            text = { Text(stringResource(Res.string.devices_delete_confirm_location, form.name)) },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    enabled = !form.isSubmitting && devicesCount == 0,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) {
                    Text(stringResource(Res.string.devices_action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete, enabled = !form.isSubmitting) {
                    Text(stringResource(Res.string.devices_action_cancel))
                }
            },
        )
        return
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = AmberDimens.DialogWidth, max = AmberDimens.DialogMaxWidth),
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(AmberDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            ) {
                Text(
                    text =
                        stringResource(
                            if (form.isEdit) {
                                Res.string.devices_dialog_edit_location
                            } else {
                                Res.string.devices_dialog_add_location
                            },
                        ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !form.isSubmitting,
                    label = { Text(stringResource(Res.string.devices_field_location_name)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_company),
                            contentDescription = null,
                        )
                    },
                    shape = RoundedCornerShape(AmberCorners.Medium),
                )

                if (form.errorRes != null) {
                    Text(
                        text = stringResource(form.errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (form.isEdit && canDelete && devicesCount > 0) {
                    Text(
                        text = stringResource(Res.string.devices_delete_blocked_non_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (form.isEdit && canDelete) {
                        IconButton(
                            onClick = onRequestDelete,
                            enabled = !form.isSubmitting && devicesCount == 0,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = stringResource(Res.string.devices_action_delete),
                                tint =
                                    if (devicesCount == 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss, enabled = !form.isSubmitting) {
                        Text(stringResource(Res.string.devices_action_cancel))
                    }
                    TextButton(
                        onClick = onSubmit,
                        enabled = form.isValid && !form.isSubmitting,
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                stringResource(
                                    if (form.isEdit) Res.string.devices_action_save else Res.string.devices_action_add,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeviceFormDialog(
    form: DeviceFormState,
    locations: List<DeviceLocation>,
    canDelete: Boolean,
    onNameChanged: (String) -> Unit,
    onExternalIdChanged: (String) -> Unit,
    onLocationSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    if (form.confirmDelete) {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(Res.string.devices_action_delete)) },
            text = { Text(stringResource(Res.string.devices_delete_confirm_device, form.name)) },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    enabled = !form.isSubmitting,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) {
                    Text(stringResource(Res.string.devices_action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete, enabled = !form.isSubmitting) {
                    Text(stringResource(Res.string.devices_action_cancel))
                }
            },
        )
        return
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var locationFilter by remember { mutableStateOf("") }
    val selectedLocation =
        remember(form.selectedLocationId, locations) {
            locations.firstOrNull { it.id == form.selectedLocationId }
        }
    val filteredLocations =
        remember(locations, locationFilter) {
            val q = locationFilter.trim()
            if (q.isEmpty()) locations else locations.filter { it.name.contains(q, ignoreCase = true) }
        }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = AmberDimens.DialogWidth, max = AmberDimens.DialogMaxWidth),
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(AmberDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            ) {
                Text(
                    text =
                        stringResource(
                            if (form.isEdit) {
                                Res.string.devices_dialog_edit_device
                            } else {
                                Res.string.devices_dialog_add_device
                            },
                        ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !form.isSubmitting,
                    label = { Text(stringResource(Res.string.devices_field_device_name)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_nav_devices),
                            contentDescription = null,
                        )
                    },
                    shape = RoundedCornerShape(AmberCorners.Medium),
                )

                OutlinedTextField(
                    value = form.externalId,
                    onValueChange = onExternalIdChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !form.isSubmitting,
                    label = { Text(stringResource(Res.string.devices_field_camera_uuid)) },
                    shape = RoundedCornerShape(AmberCorners.Medium),
                )

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { if (!form.isSubmitting) dropdownExpanded = !dropdownExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedLocation?.name.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        enabled = !form.isSubmitting,
                        label = { Text(stringResource(Res.string.devices_field_location_select)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(AmberCorners.Medium),
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp),
                    ) {
                        OutlinedTextField(
                            value = locationFilter,
                            onValueChange = { locationFilter = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(Res.string.devices_field_location_search)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_search),
                                    contentDescription = null,
                                )
                            },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AmberDimens.GapSmall, vertical = AmberDimens.GapSmall),
                            shape = RoundedCornerShape(AmberCorners.Medium),
                        )
                        filteredLocations.forEach { location ->
                            DropdownMenuItem(
                                text = { Text(location.name) },
                                onClick = {
                                    onLocationSelected(location.id)
                                    locationFilter = ""
                                    dropdownExpanded = false
                                },
                            )
                        }
                    }
                }

                if (form.errorRes != null) {
                    Text(
                        text = stringResource(form.errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (form.isEdit && canDelete) {
                        IconButton(
                            onClick = onRequestDelete,
                            enabled = !form.isSubmitting,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = stringResource(Res.string.devices_action_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss, enabled = !form.isSubmitting) {
                        Text(stringResource(Res.string.devices_action_cancel))
                    }
                    TextButton(
                        onClick = onSubmit,
                        enabled = form.isValid && !form.isSubmitting,
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                stringResource(
                                    if (form.isEdit) Res.string.devices_action_save else Res.string.devices_action_add,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
