package studio.acmenra.control.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import studio.acmenra.control.core.ui.theme.AmberDimens

@Composable
fun AmberEventRow(
    title: String,
    supportingText: String,
    icon: Painter,
    circleColor: Color,
    iconTint: Color,
    titleColor: Color,
    supportingColor: Color,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AmberDimens.ListItemHeight)
                .padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.GapSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Icon Circle
        Box(
            modifier =
                Modifier
                    .size(AmberDimens.ListIconCircle)
                    .clip(CircleShape)
                    .background(circleColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(AmberDimens.ListIcon),
                tint = iconTint,
            )
        }

        Spacer(modifier = Modifier.width(AmberDimens.GapMedium))

        // Middle: Two text lines (§1.2: both maxLines = 1, Ellipsis)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (supportingText.isNotEmpty()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(AmberDimens.GapSmall))

        trailing()
    }
}
