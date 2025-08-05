/*
 * SPDX-FileCopyrightText: AresOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.crdroid.settings

import android.view.SoundEffectConstants
import android.widget.ImageView
import android.widget.TextClock
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.android.crdroid.utils.IconTinterUtils
import com.android.settings.R
import com.crdroid.settings.fragments.Buttons
import com.crdroid.settings.fragments.LockScreen
import com.crdroid.settings.fragments.Miscellaneous
import com.crdroid.settings.fragments.Notifications
import com.crdroid.settings.fragments.QuickSettings
import com.crdroid.settings.fragments.Sound
import com.crdroid.settings.fragments.StatusBar
import com.crdroid.settings.fragments.UserInterface
import kotlinx.coroutines.delay

private data class DashboardCategoryItem(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    @DrawableRes val iconRes: Int,
    val fragmentClass: String,
)

private object DashboardDimens {
    val ScreenHorizontalPadding = 16.dp
    val OuterCorner = 24.dp
    val InnerCorner = 4.dp
    val GroupRowGap = 2.dp
    val SectionSpacing = 20.dp
    val FeaturedTileGap = 10.dp
    val RowMinHeight = 68.dp
}

private fun groupedRowShape(index: Int, count: Int): Shape {
    val outer = DashboardDimens.OuterCorner
    val inner = DashboardDimens.InnerCorner
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
internal fun CustomSettingsDashboard(
    highlightedKey: String?,
    onClearHighlight: () -> Unit,
    showResetDialog: Boolean,
    onDismissResetDialog: () -> Unit,
    onConfirmReset: () -> Unit,
    iconRevision: Int,
    onOpenCategory: (fragmentClass: String, titleRes: Int) -> Unit,
) {
    LaunchedEffect(highlightedKey) {
        if (highlightedKey != null) {
            delay(1400L)
            onClearHighlight()
        }
    }

    if (showResetDialog) {
        ResetAllDialog(
            onDismiss = onDismissResetDialog,
            onConfirm = onConfirmReset,
        )
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val systemUiItems = remember {
        listOf(
            DashboardCategoryItem(
                key = "status_bar",
                titleRes = R.string.statusbar_title,
                summaryRes = R.string.statusbar_summary,
                iconRes = R.drawable.ic_status_bar,
                fragmentClass = StatusBar::class.java.name,
            ),
            DashboardCategoryItem(
                key = "quick_settings",
                titleRes = R.string.quicksettings_title,
                summaryRes = R.string.quicksettings_summary,
                iconRes = R.drawable.ic_quick_settings,
                fragmentClass = QuickSettings::class.java.name,
            ),
            DashboardCategoryItem(
                key = "notifications",
                titleRes = R.string.notifications_title,
                summaryRes = R.string.notifications_summary,
                iconRes = R.drawable.ic_notifications,
                fragmentClass = Notifications::class.java.name,
            ),
        )
    }
    val deviceItems = remember {
        listOf(
            DashboardCategoryItem(
                key = "buttons",
                titleRes = R.string.button_title,
                summaryRes = R.string.button_summary,
                iconRes = R.drawable.ic_buttons_dashboard,
                fragmentClass = Buttons::class.java.name,
            ),
            DashboardCategoryItem(
                key = "sound",
                titleRes = R.string.sound_title,
                summaryRes = R.string.sound_summary,
                iconRes = R.drawable.ic_sound,
                fragmentClass = Sound::class.java.name,
            ),
            DashboardCategoryItem(
                key = "miscellaneous",
                titleRes = R.string.misc_title,
                summaryRes = R.string.misc_summary,
                iconRes = R.drawable.ic_misc,
                fragmentClass = Miscellaneous::class.java.name,
            ),
        )
    }

    // Leave background transparent so the host SubSettings window canvas shows through cleanly.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(rememberNestedScrollInteropConnection())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DashboardDimens.ScreenHorizontalPadding)
            .padding(top = 8.dp, bottom = 28.dp + bottomInset),
    ) {
        FeaturedVisualRow(
            highlightedKey = highlightedKey,
            iconRevision = iconRevision,
            onOpenUi = { onOpenCategory(UserInterface::class.java.name, R.string.ui_title) },
            onOpenLockScreen = { onOpenCategory(LockScreen::class.java.name, R.string.lockscreen_title) },
        )

        Spacer(Modifier.height(DashboardDimens.SectionSpacing))

        SectionHeader(text = stringResource(R.string.dashboard_section_system_ui))
        CategoryGroup(
            items = systemUiItems,
            highlightedKey = highlightedKey,
            iconRevision = iconRevision,
            onOpenCategory = onOpenCategory,
        )

        Spacer(Modifier.height(DashboardDimens.SectionSpacing))

        SectionHeader(text = stringResource(R.string.dashboard_section_device_system))
        CategoryGroup(
            items = deviceItems,
            highlightedKey = highlightedKey,
            iconRevision = iconRevision,
            onOpenCategory = onOpenCategory,
        )
    }
}

@Composable
private fun FeaturedVisualRow(
    highlightedKey: String?,
    iconRevision: Int,
    onOpenUi: () -> Unit,
    onOpenLockScreen: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 340.dp
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(DashboardDimens.FeaturedTileGap)) {
                UiFeaturedTile(
                    highlighted = highlightedKey == "user_interface",
                    onClick = onOpenUi,
                    modifier = Modifier.fillMaxWidth(),
                )
                LockScreenFeaturedTile(
                    highlighted = highlightedKey == "lock_screen",
                    iconRevision = iconRevision,
                    onClick = onOpenLockScreen,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DashboardDimens.FeaturedTileGap),
            ) {
                UiFeaturedTile(
                    highlighted = highlightedKey == "user_interface",
                    onClick = onOpenUi,
                    modifier = Modifier.weight(1f),
                )
                LockScreenFeaturedTile(
                    highlighted = highlightedKey == "lock_screen",
                    iconRevision = iconRevision,
                    onClick = onOpenLockScreen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun UiFeaturedTile(
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeaturedTileFrame(
        title = stringResource(R.string.ui_title),
        summary = stringResource(R.string.ui_summary),
        highlighted = highlighted,
        onClick = onClick,
        modifier = modifier,
    ) { cardColor ->
        PaletteClusterPreview(ringColor = cardColor)
    }
}

@Composable
private fun LockScreenFeaturedTile(
    highlighted: Boolean,
    iconRevision: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeaturedTileFrame(
        title = stringResource(R.string.lockscreen_title),
        summary = stringResource(R.string.lockscreen_summary),
        highlighted = highlighted,
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiveCompactClock()
            TintedSettingsIcon(
                key = "lock_screen",
                iconRes = R.drawable.ic_lock_screen,
                iconRevision = iconRevision,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
private fun FeaturedTileFrame(
    title: String,
    summary: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable (cardColor: Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "tileScale",
    )
    val baseCardColor = colorResource(R.color.homepage_surface_group)
    val containerColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            baseCardColor
        },
        label = "tileHighlight",
    )
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            view.playSoundEffect(SoundEffectConstants.CLICK)
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        modifier = modifier
            .heightIn(min = 136.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(DashboardDimens.OuterCorner),
        color = containerColor,
        interactionSource = interaction,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                preview(containerColor)
            }
            Spacer(Modifier.height(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PaletteClusterPreview(ringColor: Color) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        PaletteDot(color = scheme.primary, ringColor = ringColor, offsetX = 0.dp)
        PaletteDot(color = scheme.secondary, ringColor = ringColor, offsetX = (-10).dp)
        PaletteDot(color = scheme.tertiary, ringColor = ringColor, offsetX = (-20).dp)
        PaletteDot(color = scheme.primaryContainer, ringColor = ringColor, offsetX = (-30).dp)
    }
}

@Composable
private fun PaletteDot(
    color: Color,
    ringColor: Color,
    offsetX: Dp,
) {
    Box(
        modifier = Modifier
            .offset(x = offsetX)
            .size(30.dp)
            .clip(CircleShape)
            .background(ringColor)
            .padding(2.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun LiveCompactClock() {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    AndroidView(
        factory = { context ->
            TextClock(context).apply {
                format12Hour = "h:mm"
                format24Hour = "HH:mm"
                textSize = 24f
                setTextColor(textColor)
                typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                setElegantTextHeight(false)
                setIncludeFontPadding(false)
                letterSpacing = -0.02f
            }
        },
        update = { clock ->
            clock.setTextColor(textColor)
        },
    )
}

@Composable
private fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 6.dp, bottom = 10.dp),
    )
}

@Composable
private fun TintedSettingsIcon(
    key: String,
    @DrawableRes iconRes: Int,
    iconRevision: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val drawable = remember(context, key, iconRes, iconRevision) {
        context.getDrawable(iconRes)?.let { IconTinterUtils.tintDrawable(it, key, context) }
    }
    AndroidView(
        factory = { viewContext ->
            ImageView(viewContext).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
        },
        update = { imageView ->
            imageView.setImageDrawable(drawable)
        },
        modifier = modifier,
    )
}

@Composable
private fun CategoryGroup(
    items: List<DashboardCategoryItem>,
    highlightedKey: String?,
    iconRevision: Int,
    onOpenCategory: (fragmentClass: String, titleRes: Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DashboardDimens.GroupRowGap),
    ) {
        items.forEachIndexed { index, item ->
            CategoryRow(
                item = item,
                shape = groupedRowShape(index, items.size),
                highlighted = highlightedKey == item.key,
                iconRevision = iconRevision,
                onClick = { onOpenCategory(item.fragmentClass, item.titleRes) },
            )
        }
    }
}

@Composable
private fun CategoryRow(
    item: DashboardCategoryItem,
    shape: Shape,
    highlighted: Boolean,
    iconRevision: Int,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val baseCardColor = colorResource(R.color.homepage_surface_group)
    val rowColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            baseCardColor
        },
        label = "rowHighlight",
    )
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            view.playSoundEffect(SoundEffectConstants.CLICK)
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = rowColor,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DashboardDimens.RowMinHeight)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TintedSettingsIcon(
                key = item.key,
                iconRes = item.iconRes,
                iconRevision = iconRevision,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(item.summaryRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ResetAllDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reset_settings_title)) },
        text = { Text(stringResource(R.string.reset_settings_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
