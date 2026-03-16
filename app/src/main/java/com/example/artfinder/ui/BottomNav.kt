package com.example.artfinder.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.artfinder.ui.theme.*

enum class NavTab { GALLERY, VISITED, PROFILE }

data class NavItem(
    val tab: NavTab,
    val icon: ImageVector,
    val label: String
)

val navItems = listOf(
    NavItem(NavTab.GALLERY,  Icons.Default.Home,      "Gallery"),
    NavItem(NavTab.VISITED,  Icons.Default.Favorite,  "Visited"),
    NavItem(NavTab.PROFILE,  Icons.Default.Person,    "Profile")
)

@Composable
fun ArtFinderBottomNav(
    selectedTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        HorizontalDivider(color = DividerLine, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavBarBg)
                .navigationBarsPadding()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { item ->
                NavTabItem(
                    item      = item,
                    isSelected = selectedTab == item.tab,
                    onClick   = { onTabSelected(item.tab) }
                )
            }

            // Logout — separated visually at far right
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(DividerLine)
            )
            LogoutButton(onLogout = onLogout)
        }
    }
}

@Composable
private fun NavTabItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue    = if (isSelected) 1f else 0.9f,
        animationSpec  = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label          = "navScale"
    )

    Column(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                indication         = null,
                interactionSource  = remember { MutableInteractionSource() },
                onClick            = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Active tab gets a gold glow pill indicator above icon
        if (isSelected) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .background(GoldGradientH, RoundedCornerShape(1.dp))
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }

        Icon(
            imageVector        = item.icon,
            contentDescription = item.label,
            tint               = if (isSelected) Gold else TextMuted,
            modifier           = Modifier.size(22.dp)
        )

        Text(
            text  = item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize      = 9.sp,
                letterSpacing = 0.8.sp
            ),
            color = if (isSelected) Gold else TextMuted
        )
    }
}

@Composable
private fun LogoutButton(onLogout: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(ErrorRed.copy(alpha = 0.08f))
            .clickable(
                indication        = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick           = onLogout
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector        = Icons.Default.ExitToApp,
            contentDescription = "Logout",
            tint               = ErrorRed.copy(alpha = 0.7f),
            modifier           = Modifier.size(18.dp)
        )
    }
}