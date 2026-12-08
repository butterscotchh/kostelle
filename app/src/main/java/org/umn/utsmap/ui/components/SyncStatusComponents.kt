package org.umn.utsmap.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.work.WorkInfo
import kotlinx.coroutines.delay
import org.umn.utsmap.notification.KostellaNotificationHelper
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.WarmSand

private val SyncPendingYellow = Color(0xFFD97706)
private val SyncPendingYellowBg = Color(0xFFFEF3C7)

enum class SyncBadgeMode {
    SYNCED,
    SYNCING,
    PENDING,
    OFFLINE,
    LOCAL_ONLY
}

fun resolveSyncBadgeMode(
    isSupabaseConfigured: Boolean,
    isOnline: Boolean,
    isSyncing: Boolean,
    workState: WorkInfo.State?,
    pendingSyncCount: Int
): SyncBadgeMode {
    return when {
        !isSupabaseConfigured -> SyncBadgeMode.LOCAL_ONLY
        isSyncing || workState == WorkInfo.State.RUNNING -> SyncBadgeMode.SYNCING
        !isOnline -> SyncBadgeMode.OFFLINE
        pendingSyncCount > 0 -> SyncBadgeMode.PENDING
        else -> SyncBadgeMode.SYNCED
    }
}

@Composable
fun SyncStatusPill(
    isOnline: Boolean,
    isSyncing: Boolean,
    isSupabaseConfigured: Boolean,
    pendingSyncCount: Int,
    workState: WorkInfo.State? = null,
    modifier: Modifier = Modifier
) {
    val mode = resolveSyncBadgeMode(
        isSupabaseConfigured = isSupabaseConfigured,
        isOnline = isOnline,
        isSyncing = isSyncing,
        workState = workState,
        pendingSyncCount = pendingSyncCount
    )

    val (description, icon, containerColor, contentColor) = when (mode) {
        SyncBadgeMode.SYNCED -> Quad(
            "Data sudah tersinkron",
            Icons.Default.CloudDone,
            MutedGreen.copy(alpha = 0.14f),
            MutedGreen
        )
        SyncBadgeMode.SYNCING -> Quad(
            "Menyinkronkan data",
            Icons.Default.CloudSync,
            SyncPendingYellowBg,
            SyncPendingYellow
        )
        SyncBadgeMode.PENDING -> Quad(
            "Menunggu sinkronisasi ($pendingSyncCount)",
            Icons.Default.CloudQueue,
            SyncPendingYellowBg,
            SyncPendingYellow
        )
        SyncBadgeMode.OFFLINE -> {
            if (pendingSyncCount > 0) {
                Quad(
                    "Offline, $pendingSyncCount perubahan menunggu sync",
                    Icons.Default.CloudOff,
                    SyncPendingYellowBg,
                    SyncPendingYellow
                )
            } else {
                Quad(
                    "Offline",
                    Icons.Default.CloudOff,
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        SyncBadgeMode.LOCAL_ONLY -> Quad(
            "Penyimpanan lokal",
            Icons.Default.CloudOff,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .testTag("sync_status_pill"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KostellaPullToRefreshBox(
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    var localRefreshing by remember { mutableStateOf(false) }
    var sawSyncStart by remember { mutableStateOf(false) }

    LaunchedEffect(localRefreshing, isSyncing) {
        if (!localRefreshing) return@LaunchedEffect
        if (isSyncing) {
            sawSyncStart = true
        } else {
            delay(if (sawSyncStart) 120L else 450L)
            localRefreshing = false
            sawSyncStart = false
        }
    }

    val pullState = rememberPullToRefreshState()
    val refreshing = localRefreshing || isSyncing

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            localRefreshing = true
            sawSyncStart = isSyncing
            onRefresh()
        },
        state = pullState,
        modifier = modifier,
        contentAlignment = contentAlignment,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = refreshing,
                containerColor = MaterialTheme.colorScheme.surface,
                color = EarthyBrown,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        content = content
    )
}

@Composable
fun SyncProgressStrip(
    isSyncing: Boolean,
    workState: WorkInfo.State? = null,
    modifier: Modifier = Modifier
) {
    val active = isSyncing || workState == WorkInfo.State.RUNNING
    AnimatedVisibility(
        visible = active,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .testTag("sync_progress_indicator"),
            color = SyncPendingYellow,
            trackColor = WarmSand
        )
    }
}

@Composable
fun NotificationPermissionPromptCard(
    modifier: Modifier = Modifier
) {
    if (!KostellaNotificationHelper.requiresRuntimePermission()) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(KostellaNotificationHelper.hasNotificationPermission(context))
    }
    var dismissed by remember { mutableStateOf(false) }
    var deniedOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = KostellaNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            deniedOnce = true
        }
    }

    if (hasPermission || dismissed) return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_permission_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EarthyBrown.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = EarthyBrown,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktifkan Notifikasi Lokal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (deniedOnce) {
                            "Izin notifikasi belum aktif. Aktifkan lewat tombol di bawah atau pengaturan aplikasi."
                        } else {
                            "Terima info tagihan baru, status ACC sewa, dan konfirmasi sinkronisasi otomatis."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { dismissed = true },
                    modifier = Modifier.testTag("btn_dismiss_notifications")
                ) {
                    Text("Nanti", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.size(4.dp))
                Button(
                    onClick = {
                        if (deniedOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                val fallback = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(fallback)
                            }
                        } else {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown),
                    modifier = Modifier.testTag("btn_allow_notifications")
                ) {
                    Text(
                        text = if (deniedOnce) "Buka Pengaturan" else "Izinkan",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
