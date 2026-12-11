package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.PixgramTab
import com.example.ui.theme.PixgramTheme

val LocalPixgramBottomBarPadding = compositionLocalOf { 0.dp }

internal fun liquidGlassTabIndex(tab: PixgramTab): Int =
    PixgramTab.entries.indexOf(tab).coerceAtLeast(0)

internal fun liquidGlassBottomClearanceDp(isLiquidGlass: Boolean): Int =
    if (isLiquidGlass) 96 else 0

@Composable
fun PixgramBottomBar(
    selectedTab: PixgramTab,
    hasUnreadSubscriptions: Boolean,
    onSelectTab: (PixgramTab) -> Unit,
    modifier: Modifier = Modifier,
    isLiquidGlass: Boolean = true,
    useDarkGlass: Boolean = false
) {
    if (isLiquidGlass) {
        LiquidGlassBottomBar(
            selectedTab = selectedTab,
            hasUnreadSubscriptions = hasUnreadSubscriptions,
            onSelectTab = onSelectTab,
            useDarkGlass = useDarkGlass,
            modifier = modifier
        )
    } else {
        ClassicBottomBar(
            selectedTab = selectedTab,
            hasUnreadSubscriptions = hasUnreadSubscriptions,
            onSelectTab = onSelectTab,
            modifier = modifier
        )
    }
}

@Composable
private fun LiquidGlassBottomBar(
    selectedTab: PixgramTab,
    hasUnreadSubscriptions: Boolean,
    onSelectTab: (PixgramTab) -> Unit,
    useDarkGlass: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val darkGlass = useDarkGlass || palette.canvas.luminance() < 0.5f
    val capsuleShape = RoundedCornerShape(34.dp)
    val lensShape = RoundedCornerShape(28.dp)

    val capsuleBaseBrush = remember(darkGlass) {
        if (darkGlass) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2B303A).copy(alpha = 0.84f),
                    Color(0xFF15181E).copy(alpha = 0.76f),
                    Color(0xFF1F242D).copy(alpha = 0.86f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.86f),
                    Color(0xFFF3F6FB).copy(alpha = 0.74f),
                    Color(0xFFE9EFF8).copy(alpha = 0.82f)
                )
            )
        }
    }

    val causticSheenBrush = remember(darkGlass) {
        if (darkGlass) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent,
                    Color(0xFF7CA9FF).copy(alpha = 0.10f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.44f),
                    Color.Transparent,
                    Color(0xFFD5E4FF).copy(alpha = 0.22f)
                )
            )
        }
    }

    val rimBorder = remember(darkGlass) {
        if (darkGlass) {
            BorderStroke(
                width = 1.15.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.24f)
                    )
                )
            )
        } else {
            BorderStroke(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.44f),
                        Color(0xFFB5C3D8).copy(alpha = 0.52f)
                    )
                )
            )
        }
    }

    val lensFillBrush = remember(darkGlass) {
        if (darkGlass) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0xFFE7EEF8).copy(alpha = 0.80f)
                )
            )
        }
    }

    val lensBorder = remember(darkGlass) {
        if (darkGlass) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
            )
        } else {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f),
                        Color(0xFFC4D1E3).copy(alpha = 0.55f)
                    )
                )
            )
        }
    }

    val cutoutColor = if (darkGlass) Color(0xFF1E222A) else Color(0xFFF3F6FB)
    val selectedTintTarget = if (darkGlass) Color.White else Color(0xFF0F0F0F)
    val unselectedTintTarget = if (darkGlass) {
        Color.White.copy(alpha = 0.72f)
    } else {
        Color(0xFF0F0F0F).copy(alpha = 0.68f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (darkGlass) 18.dp else 14.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.28f)
                )
                .clip(capsuleShape)
                .background(brush = capsuleBaseBrush, shape = capsuleShape)
                .background(brush = causticSheenBrush, shape = capsuleShape)
                .border(border = rimBorder, shape = capsuleShape)
        ) {
            // Subtle top glass specular highlight + bottom refractive sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topHighlightY = 1.5.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (darkGlass) 0.28f else 0.85f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, topHighlightY),
                    end = Offset(size.width * 0.92f, topHighlightY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val bottomSheenY = size.height - 2.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            (if (darkGlass) Color(0xFF8FB4FF) else Color.White).copy(
                                alpha = if (darkGlass) 0.16f else 0.55f
                            ),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.14f, bottomSheenY),
                    end = Offset(size.width * 0.86f, bottomSheenY),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                val tabCount = PixgramTab.entries.size.coerceAtLeast(1)
                val tabWidth: Dp = maxWidth / tabCount
                val selectedIndex = liquidGlassTabIndex(selectedTab)
                val pillOffsetX by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "liquidGlassPillOffset"
                )

                // Sliding Liquid Glass lens pill
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillOffsetX.roundToPx(), 0) }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                        .shadow(
                            elevation = if (darkGlass) 6.dp else 4.dp,
                            shape = lensShape,
                            ambientColor = Color.Black.copy(alpha = 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.16f)
                        )
                        .clip(lensShape)
                        .background(brush = lensFillBrush, shape = lensShape)
                        .border(border = lensBorder, shape = lensShape)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassNavItem(
                        label = stringResource(R.string.nav_home),
                        selected = selectedTab == PixgramTab.HOME,
                        selectedTint = selectedTintTarget,
                        unselectedTint = unselectedTintTarget,
                        onClick = { onSelectTab(PixgramTab.HOME) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_home"),
                        icon = { isSelected, tint ->
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.nav_home),
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    )

                    LiquidGlassNavItem(
                        label = stringResource(R.string.nav_shorts),
                        selected = selectedTab == PixgramTab.SHORTS,
                        selectedTint = selectedTintTarget,
                        unselectedTint = unselectedTintTarget,
                        onClick = { onSelectTab(PixgramTab.SHORTS) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_shorts"),
                        icon = { isSelected, tint ->
                            ShortsNavIcon(
                                selected = isSelected,
                                tint = tint,
                                innerColor = cutoutColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )

                    LiquidGlassNavItem(
                        label = stringResource(R.string.nav_subscriptions),
                        selected = selectedTab == PixgramTab.SUBSCRIPTIONS,
                        selectedTint = selectedTintTarget,
                        unselectedTint = unselectedTintTarget,
                        onClick = { onSelectTab(PixgramTab.SUBSCRIPTIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_subscriptions"),
                        icon = { isSelected, tint ->
                            SubscriptionsNavIcon(
                                selected = isSelected,
                                showRedDot = hasUnreadSubscriptions,
                                tint = tint,
                                badgeColor = palette.badgeRed,
                                canvasColor = cutoutColor,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    )

                    LiquidGlassNavItem(
                        label = stringResource(R.string.nav_notifications),
                        selected = selectedTab == PixgramTab.NOTIFICATIONS,
                        selectedTint = selectedTintTarget,
                        unselectedTint = unselectedTintTarget,
                        onClick = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_notifications"),
                        icon = { isSelected, tint ->
                            NotificationsNavIcon(
                                selected = isSelected,
                                showRedDot = hasUnreadSubscriptions && selectedTab != PixgramTab.NOTIFICATIONS,
                                tint = tint,
                                badgeColor = palette.badgeRed,
                                canvasColor = cutoutColor,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    )

                    LiquidGlassNavItem(
                        label = stringResource(R.string.nav_library),
                        selected = selectedTab == PixgramTab.LIBRARY,
                        selectedTint = selectedTintTarget,
                        unselectedTint = unselectedTintTarget,
                        onClick = { onSelectTab(PixgramTab.LIBRARY) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_library"),
                        icon = { isSelected, tint ->
                            LibraryNavIcon(
                                selected = isSelected,
                                tint = tint,
                                canvasColor = cutoutColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassNavItem(
    label: String,
    selected: Boolean,
    selectedTint: Color,
    unselectedTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Boolean, Color) -> Unit
) {
    val contentTint by animateColorAsState(
        targetValue = if (selected) selectedTint else unselectedTint,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "liquidGlassNavTint"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(selected, contentTint)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ClassicBottomBar(
    selectedTab: PixgramTab,
    hasUnreadSubscriptions: Boolean,
    onSelectTab: (PixgramTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = stringResource(R.string.nav_home),
                    selected = selectedTab == PixgramTab.HOME,
                    onClick = { onSelectTab(PixgramTab.HOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_home"),
                    icon = { isSelected, tint ->
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = stringResource(R.string.nav_home),
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                )

                BottomNavItem(
                    label = stringResource(R.string.nav_shorts),
                    selected = selectedTab == PixgramTab.SHORTS,
                    onClick = { onSelectTab(PixgramTab.SHORTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_shorts"),
                    icon = { isSelected, tint ->
                        ShortsNavIcon(
                            selected = isSelected,
                            tint = tint,
                            innerColor = palette.canvas
                        )
                    }
                )

                BottomNavItem(
                    label = stringResource(R.string.nav_subscriptions),
                    selected = selectedTab == PixgramTab.SUBSCRIPTIONS,
                    onClick = { onSelectTab(PixgramTab.SUBSCRIPTIONS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_subscriptions"),
                    icon = { isSelected, tint ->
                        SubscriptionsNavIcon(
                            selected = isSelected,
                            showRedDot = hasUnreadSubscriptions,
                            tint = tint,
                            badgeColor = palette.badgeRed,
                            canvasColor = palette.canvas
                        )
                    }
                )

                BottomNavItem(
                    label = stringResource(R.string.nav_notifications),
                    selected = selectedTab == PixgramTab.NOTIFICATIONS,
                    onClick = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_notifications"),
                    icon = { isSelected, tint ->
                        NotificationsNavIcon(
                            selected = isSelected,
                            showRedDot = hasUnreadSubscriptions && selectedTab != PixgramTab.NOTIFICATIONS,
                            tint = tint,
                            badgeColor = palette.badgeRed,
                            canvasColor = palette.canvas
                        )
                    }
                )

                BottomNavItem(
                    label = stringResource(R.string.nav_library),
                    selected = selectedTab == PixgramTab.LIBRARY,
                    onClick = { onSelectTab(PixgramTab.LIBRARY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_library"),
                    icon = { isSelected, tint ->
                        LibraryNavIcon(selected = isSelected, tint = tint, canvasColor = palette.canvas)
                    }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Boolean, Color) -> Unit
) {
    val palette = PixgramTheme.palette
    val contentTint by animateColorAsState(
        targetValue = if (selected) palette.ink else palette.ink.copy(alpha = 0.85f),
        label = "navTint"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 44.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navIndicator"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(selected, contentTint)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(2.75.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) palette.ink else Color.Transparent)
        )
    }
}

@Composable
private fun ShortsNavIcon(
    selected: Boolean,
    tint: Color,
    innerColor: Color = Color.White,
    modifier: Modifier = Modifier.size(25.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.08f
        val boltPath = Path().apply {
            moveTo(w * 0.62f, h * 0.12f)
            lineTo(w * 0.25f, h * 0.34f)
            cubicTo(w * 0.16f, h * 0.40f, w * 0.18f, h * 0.53f, w * 0.28f, h * 0.57f)
            lineTo(w * 0.38f, h * 0.61f)
            lineTo(w * 0.23f, h * 0.70f)
            cubicTo(w * 0.15f, h * 0.76f, w * 0.18f, h * 0.89f, w * 0.30f, h * 0.89f)
            lineTo(w * 0.75f, h * 0.66f)
            cubicTo(w * 0.84f, h * 0.60f, w * 0.82f, h * 0.47f, w * 0.72f, h * 0.43f)
            lineTo(w * 0.62f, h * 0.39f)
            lineTo(w * 0.76f, h * 0.30f)
            cubicTo(w * 0.84f, h * 0.24f, w * 0.76f, h * 0.10f, w * 0.62f, h * 0.12f)
            close()
        }
        drawPath(
            path = boltPath,
            color = tint,
            style = if (selected) Fill else Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val playPath = Path().apply {
            moveTo(w * 0.44f, h * 0.39f)
            lineTo(w * 0.61f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.61f)
            close()
        }
        drawPath(
            path = playPath,
            color = if (selected) innerColor else tint,
            style = Fill
        )
    }
}

@Composable
private fun SubscriptionsNavIcon(
    selected: Boolean,
    showRedDot: Boolean,
    tint: Color,
    badgeColor: Color,
    canvasColor: Color,
    modifier: Modifier = Modifier.size(26.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.075f

        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.15f),
            end = Offset(w * 0.72f, h * 0.15f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.26f),
            end = Offset(w * 0.80f, h * 0.26f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        val boxTop = h * 0.36f
        val boxHeight = h * 0.52f
        val boxLeft = w * 0.12f
        val boxWidth = w * 0.76f
        drawRoundRect(
            color = tint,
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = if (selected) Fill else Stroke(width = stroke)
        )

        val playPath = Path().apply {
            moveTo(w * 0.44f, boxTop + boxHeight * 0.27f)
            lineTo(w * 0.62f, boxTop + boxHeight * 0.50f)
            lineTo(w * 0.44f, boxTop + boxHeight * 0.73f)
            close()
        }
        drawPath(
            path = playPath,
            color = if (selected) canvasColor else tint,
            style = Fill
        )

        if (showRedDot) {
            val dotCenter = Offset(w * 0.85f, h * 0.24f)
            drawCircle(
                color = canvasColor,
                radius = w * 0.18f,
                center = dotCenter
            )
            drawCircle(
                color = badgeColor,
                radius = w * 0.14f,
                center = dotCenter
            )
        }
    }
}

@Composable
private fun LibraryNavIcon(
    selected: Boolean,
    tint: Color,
    canvasColor: Color,
    modifier: Modifier = Modifier.size(25.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.075f

        val backPath = Path().apply {
            moveTo(w * 0.14f, h * 0.28f)
            lineTo(w * 0.14f, h * 0.84f)
            lineTo(w * 0.72f, h * 0.84f)
        }
        drawPath(
            path = backPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val left = w * 0.26f
        val top = h * 0.14f
        val cardSize = w * 0.60f
        drawRoundRect(
            color = tint,
            topLeft = Offset(left, top),
            size = Size(cardSize, cardSize),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = if (selected) Fill else Stroke(width = stroke)
        )

        val playPath = Path().apply {
            moveTo(left + cardSize * 0.37f, top + cardSize * 0.27f)
            lineTo(left + cardSize * 0.70f, top + cardSize * 0.50f)
            lineTo(left + cardSize * 0.37f, top + cardSize * 0.73f)
            close()
        }
        drawPath(
            path = playPath,
            color = if (selected) canvasColor else tint,
            style = Fill
        )
    }
}

@Composable
private fun NotificationsNavIcon(
    selected: Boolean,
    showRedDot: Boolean,
    tint: Color,
    badgeColor: Color,
    canvasColor: Color,
    modifier: Modifier = Modifier.size(25.dp)
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) Icons.Filled.Notifications else Icons.Outlined.Notifications,
            contentDescription = stringResource(R.string.nav_notifications),
            tint = tint,
            modifier = Modifier.fillMaxSize()
        )
        if (showRedDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(canvasColor)
                    .padding(1.5.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(badgeColor)
            )
        }
    }
}
