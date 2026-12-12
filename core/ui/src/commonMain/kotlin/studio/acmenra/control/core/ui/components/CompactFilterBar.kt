package studio.acmenra.control.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_filters_title
import studio.acmenra.control.core.ui.generated.resources.ic_expand_less
import studio.acmenra.control.core.ui.generated.resources.ic_expand_more
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens

@Composable
fun CompactFilterBar(
    isExpanded: Boolean,
    activeFiltersCount: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .height(AmberDimens.EventsCompactFilterBarHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle,
                ),
        shape = RoundedCornerShape(AmberCorners.Medium),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = AmberDimens.ScreenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.events_filters_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (activeFiltersCount > 0) {
                Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                Surface(
                    shape = RoundedCornerShape(AmberCorners.Small),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "$activeFiltersCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier =
                            Modifier.padding(
                                horizontal = AmberDimens.StatusBadgePaddingHorizontal,
                                vertical = AmberDimens.StatusBadgePaddingVertical,
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Icon(
                painter =
                    painterResource(
                        if (isExpanded) Res.drawable.ic_expand_less else Res.drawable.ic_expand_more,
                    ),
                contentDescription = null,
                modifier = Modifier.size(AmberDimens.ListIcon),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
