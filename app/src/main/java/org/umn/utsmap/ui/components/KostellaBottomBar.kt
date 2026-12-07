package org.umn.utsmap.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.TextSecondary

private data class TenantNavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TENANT_NAV_TABS = listOf(
    TenantNavTab(0, "Cari", Icons.Filled.Search, Icons.Outlined.Search, "nav_tab_cari"),
    TenantNavTab(1, "Sewa", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_sewa"),
    TenantNavTab(2, "Tagihan", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_tab_tagihan"),
    TenantNavTab(3, "Akun", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_akun")
)

@Composable
fun KostellaBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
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
        TENANT_NAV_TABS.forEach { tab ->
            val selected = selectedTab == tab.index
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label) },
                selected = selected,
                onClick = { onTabSelected(tab.index) },
                modifier = Modifier.testTag(tab.testTag),
                colors = itemColors
            )
        }
    }
}