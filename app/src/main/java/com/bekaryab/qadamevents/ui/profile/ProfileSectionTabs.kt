package com.bekaryab.qadamevents.ui.profile

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamAccentPurple
import com.bekaryab.qadamevents.ui.theme.QadamDivider
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy

/** Secondary navigation inside the Profile screen (not the bottom bar). */
enum class ProfileSection(
    val label: String,
    @DrawableRes val iconRes: Int,
    @DrawableRes val selectedIconRes: Int = iconRes
) {
    MY_EVENTS("MY EVENTS", R.drawable.ic_events),
    SAVES("SAVES", R.drawable.ic_bookmark_outline, R.drawable.ic_bookmark),
    LIKES("LIKES", R.drawable.ic_heart_outline, R.drawable.ic_heart),
    ARCHIVED("ARCHIVED", R.drawable.ic_archive),
    SETTINGS("SETTINGS", R.drawable.ic_settings)
}

private val TabActive = QadamNavy
private val TabMuted = QadamMutedText
private val IndicatorAccent = QadamAccentPurple
private val BaselineDivider = QadamDivider

@Composable
fun ProfileSectionTabs(
    selected: ProfileSection,
    onTabSelected: (ProfileSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = ProfileSection.entries
    val selectedIndex = sections.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val tabWidth = maxWidth / sections.size
        val indicatorWidth = tabWidth * 0.56f
        val targetOffset = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2f

        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "profile-tab-indicator"
        )

        // Табтардың астындағы жіңішке негізгі сызық
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(BaselineDivider.copy(alpha = 0.5f))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sections.forEach { section ->
                SectionTab(
                    section = section,
                    selected = section == selected,
                    onClick = { onTabSelected(section) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Жылжып отыратын белсенді сызықша
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = indicatorOffset)
                .width(indicatorWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(IndicatorAccent)
        )
    }
}

@Composable
private fun RowScope.SectionTab(
    section: ProfileSection,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) TabActive else TabMuted,
        animationSpec = tween(durationMillis = 220),
        label = "profile-tab-color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "profile-tab-scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(bottom = 4.dp)
    ) {
        Icon(
            painter = painterResource(
                id = if (selected) section.selectedIconRes else section.iconRes
            ),
            contentDescription = section.label,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )

        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 60)) +
                    expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = tween(durationMillis = 220)
                    ) +
                    slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(durationMillis = 220)
                    ),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                    shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = tween(durationMillis = 180)
                    )
        ) {
            Text(
                text = section.label,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.4.sp,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileSectionTabsPreview() {
    Box(
        modifier = Modifier
            .background(Color(0xFFDDF3F5))
            .padding(horizontal = 12.dp, vertical = 16.dp)
    ) {
        ProfileSectionTabs(
            selected = ProfileSection.LIKES,
            onTabSelected = {}
        )
    }
}