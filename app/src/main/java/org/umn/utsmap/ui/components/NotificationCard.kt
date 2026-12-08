package org.umn.utsmap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.utsmap.data.model.NotificationItem
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.TextSecondary
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark

@Composable
fun NotificationCard(
    item: NotificationItem,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isCancelledOrRejected = item.statusBadge.equals("Dibatalkan", ignoreCase = true) ||
        item.statusBadge.equals("Ditolak", ignoreCase = true)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.isPaid) Icons.Default.CheckCircle else Icons.Default.Notifications,
                contentDescription = null,
                tint = when {
                    item.isPaid -> MutedGreen
                    isCancelledOrRejected -> TerracottaError
                    else -> EarthyBrown
                },
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    item.statusBadge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = when {
                                item.isPaid -> MutedGreen.copy(alpha = 0.16f)
                                isCancelledOrRejected -> TerracottaError.copy(alpha = 0.14f)
                                else -> WarmOchre.copy(alpha = 0.16f)
                            }
                        ) {
                            Text(
                                text = badge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    item.isPaid -> MutedGreenDark
                                    isCancelledOrRejected -> TerracottaError
                                    else -> WarmOchreDark
                                }
                            )
                        }
                    }
                }
                Text(text = item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = item.timestamp, fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}