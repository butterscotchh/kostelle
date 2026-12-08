package org.umn.utsmap.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.utsmap.R
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.TextSecondary
import org.umn.utsmap.ui.theme.WarmOchre

@DrawableRes
fun resolveKosImageRes(kosId: Int, imageRes: String = ""): Int {
    return when {
        imageRes == "kos1" || imageRes == "cemara_residence" -> R.drawable.kos1
        imageRes == "kos2" || imageRes == "taman_sari" -> R.drawable.kos2
        imageRes == "kos3" -> R.drawable.kos3
        imageRes == "kos4" -> R.drawable.kos4
        else -> when ((kosId - 1).mod(4)) {
            0 -> R.drawable.kos1
            1 -> R.drawable.kos2
            2 -> R.drawable.kos3
            else -> R.drawable.kos4
        }
    }
}

@Composable
fun KosCard(
    kos: Kos,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit = {},
    userDistanceLabel: String? = null
) {
    val isAvailable = kos.availableRooms > 0
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kos_card_${kos.id}")
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                KosPhoto(
                    kosId = kos.id,
                    imageRes = kos.imageRes,
                    imageUri = kos.imageUri,
                    contentDescription = kos.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Surface(
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.94f)
                ) {
                    Text(
                        text = if (isAvailable) "${kos.roomType} · Sisa ${kos.availableRooms} kamar" else "${kos.roomType} · Penuh",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAvailable) EarthyBrown else TerracottaError
                    )
                }

                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.94f))
                        .testTag("favorite_btn_${kos.id}")
                ) {
                    Icon(
                        imageVector = if (kos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (kos.isFavorite) "Hapus dari favorit" else "Simpan ke favorit",
                        tint = if (kos.isFavorite) EarthyBrown else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = kos.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = WarmOchre,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${kos.rating} (${kos.reviewCount})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                val distancePrefix = if (userDistanceLabel != null) {
                    "$userDistanceLabel dari Anda"
                } else {
                    kos.distanceToCampus
                }
                Text(
                    text = "$distancePrefix · ${kos.facilities.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = kos.price,
                        style = MaterialTheme.typography.titleMedium,
                        color = EarthyBrown,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isAvailable) MutedGreen.copy(alpha = 0.14f) else TerracottaError.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isAvailable) "Tersedia" else "Penuh",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = if (isAvailable) MutedGreenDark else TerracottaError,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}