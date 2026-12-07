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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.TextSecondary

private data class OwnerNavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val OWNER_NAV_TABS = listOf(
    OwnerNavTab(0, "Beranda", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "owner_tab_dashboard"),
    OwnerNavTab(1, "Kamar", Icons.Filled.Bed, Icons.Outlined.Bed, "owner_tab_kamar"),
    OwnerNavTab(2, "Tagihan", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "owner_tab_tagihan"),
    OwnerNavTab(3, "Akun", Icons.Filled.Person, Icons.Outlined.Person, "owner_tab_akun")
)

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
        OWNER_NAV_TABS.forEach { tab ->
            val selected = selectedTab == tab.index
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                selected = selected,
                onClick = { onTabSelected(tab.index) },
                modifier = Modifier.testTag(tab.testTag),
                colors = itemColors
            )
        }
    }
}
