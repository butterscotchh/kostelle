package org.umn.utsmap.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.TextSecondary

@Composable
fun OwnerBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = EarthyBrown,
        selectedTextColor = EarthyBrown,
        indicatorColor = EarthyBrown.copy(alpha = 0.14f),
        unselectedIconColor = TextSecondary,
        unselectedTextColor = TextSecondary
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        NavigationBarItem(
            icon = {
                Icon(
                    imageVector = if (selectedTab == 0) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                    contentDescription = "Beranda"
                )
            },
            label = {
                Text("Beranda", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            },
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.testTag("owner_tab_dashboard"),
            colors = itemColors
        )
        NavigationBarItem(
            icon = {
                Icon(
                    imageVector = if (selectedTab == 1) Icons.Filled.Bed else Icons.Outlined.Bed,
                    contentDescription = "Kamar"
                )
            },
            label = {
                Text("Kamar", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            },
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.testTag("owner_tab_kamar"),
            colors = itemColors
        )
        NavigationBarItem(
            icon = {
                Icon(
                    imageVector = if (selectedTab == 2) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = "Tagihan"
                )
            },
            label = {
                Text("Tagihan", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            },
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            modifier = Modifier.testTag("owner_tab_tagihan"),
            colors = itemColors
        )
        NavigationBarItem(
            icon = {
                Icon(
                    imageVector = if (selectedTab == 3) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = "Akun"
                )
            },
            label = {
                Text("Akun", fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            },
            selected = selectedTab == 3,
            onClick = { onTabSelected(3) },
            modifier = Modifier.testTag("owner_tab_akun"),
            colors = itemColors
        )
    }
}
