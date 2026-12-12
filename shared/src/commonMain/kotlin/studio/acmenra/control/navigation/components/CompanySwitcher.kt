package studio.acmenra.control.navigation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.access.domain.model.CompanyBrief
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.company_status_active
import studio.acmenra.control.core.ui.generated.resources.company_status_restricted
import studio.acmenra.control.core.ui.generated.resources.company_status_unknown
import studio.acmenra.control.core.ui.generated.resources.company_switcher_all_vendor
import studio.acmenra.control.core.ui.generated.resources.company_switcher_dialog_title
import studio.acmenra.control.core.ui.generated.resources.company_switcher_global_users
import studio.acmenra.control.core.ui.generated.resources.company_switcher_open
import studio.acmenra.control.core.ui.generated.resources.company_switcher_select
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_drop_down
import studio.acmenra.control.core.ui.generated.resources.ic_check_circle
import studio.acmenra.control.core.ui.generated.resources.ic_company
import studio.acmenra.control.core.ui.generated.resources.nav_item_statistics
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens

const val COMPANY_SEARCH_THRESHOLD = 3
const val DROPDOWN_MAX_ITEMS = 5

@Composable
fun DesktopCompanySelector(
    currentCompanyName: String,
    isRestricted: Boolean,
    canSwitch: Boolean,
    companies: List<CompanyBrief>,
    selectedCompanyId: String?,
    onSelectCompany: (String) -> Unit,
    modifier: Modifier = Modifier,
    canOpenCompaniesDashboard: Boolean = false,
    onOpenFullDialog: (() -> Unit)? = null,
    onSelectAllCompanies: (() -> Unit)? = null,
    canManageGlobalUsers: Boolean = false,
    isGlobalUsersSelected: Boolean = false,
    onSelectGlobalUsers: (() -> Unit)? = null,
    onOpenStatistics: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val borderColor =
        if (isRestricted) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.outline
        }

    Box(modifier = modifier) {
        Surface(
            onClick = {
                if (canSwitch || onOpenStatistics != null) {
                    expanded = true
                }
            },
            enabled = canSwitch || onOpenStatistics != null,
            modifier =
                Modifier
                    .width(AmberDimens.CompanySwitcherWidth)
                    .height(AmberDimens.CompanySwitcherHeight)
                    .clip(RoundedCornerShape(AmberCorners.Small)),
            shape = RoundedCornerShape(AmberCorners.Small),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border =
                BorderStroke(
                    width = AmberDimens.OutlinedBorderWidth,
                    color = borderColor,
                ),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = AmberDimens.GapMedium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                Text(
                    text = currentCompanyName.ifBlank { stringResource(Res.string.company_switcher_select) },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isRestricted) {
                    CompanyStatusBadge(status = CompanyStatus.RESTRICTED)
                }
                if (canSwitch || onOpenStatistics != null) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_drop_down),
                        contentDescription = stringResource(Res.string.company_switcher_open),
                        modifier = Modifier.size(AmberDimens.ListIcon),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(AmberCorners.ExtraSmall),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            if (onOpenStatistics != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.nav_item_statistics)) },
                    onClick = {
                        expanded = false
                        onOpenStatistics()
                    },
                )
            }
            if (canOpenCompaniesDashboard && onSelectAllCompanies != null) {
                val isAllSelected = selectedCompanyId == null && !isGlobalUsersSelected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.company_switcher_all_vendor),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectAllCompanies()
                    },
                    trailingIcon =
                        if (isAllSelected) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(AmberDimens.ListIcon),
                                )
                            }
                        } else {
                            null
                        },
                )
            }

            if (canManageGlobalUsers && onSelectGlobalUsers != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.company_switcher_global_users),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectGlobalUsers()
                    },
                    trailingIcon =
                        if (isGlobalUsersSelected) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(AmberDimens.ListIcon),
                                )
                            }
                        } else {
                            null
                        },
                )
            }

            val hasVendorItems = canOpenCompaniesDashboard || canManageGlobalUsers
            if (onOpenFullDialog != null && (companies.size > DROPDOWN_MAX_ITEMS || hasVendorItems)) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.company_switcher_dialog_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onOpenFullDialog()
                    },
                )
            }

            val displayCompanies =
                if (onOpenFullDialog != null && companies.size > DROPDOWN_MAX_ITEMS) {
                    companies.take(DROPDOWN_MAX_ITEMS)
                } else {
                    companies
                }

            displayCompanies.forEach { company ->
                val isSelected = company.id == selectedCompanyId
                DropdownMenuItem(
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = company.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (company.status == CompanyStatus.RESTRICTED) {
                                CompanyStatusBadge(status = company.status)
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectCompany(company.id)
                    },
                    trailingIcon =
                        if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(AmberDimens.ListIcon),
                                )
                            }
                        } else {
                            null
                        },
                )
            }
        }
    }
}

@Composable
fun MobileCompanyIconButton(
    isRestricted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    companyName: String? = null,
) {
    val baseDescription = stringResource(Res.string.company_switcher_open)
    val contentDesc =
        if (!companyName.isNullOrBlank()) {
            "$companyName, $baseDescription"
        } else {
            baseDescription
        }

    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_company),
            contentDescription = contentDesc,
            modifier = Modifier.size(AmberDimens.ListIcon),
            tint =
                if (isRestricted) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
    }
}

@Composable
fun CompanyStatusBadge(
    status: CompanyStatus,
    modifier: Modifier = Modifier,
) {
    val (textRes, bgColor, textColor) =
        when (status) {
            CompanyStatus.ACTIVE ->
                Triple(
                    Res.string.company_status_active,
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )

            CompanyStatus.RESTRICTED ->
                Triple(
                    Res.string.company_status_restricted,
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )

            CompanyStatus.UNKNOWN ->
                Triple(
                    Res.string.company_status_unknown,
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }

    Box(
        modifier =
            modifier
                .background(
                    color = bgColor,
                    shape = RoundedCornerShape(AmberCorners.ExtraSmall),
                ).padding(
                    horizontal = AmberDimens.StatusBadgePaddingHorizontal,
                    vertical = AmberDimens.StatusBadgePaddingVertical,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
        )
    }
}
