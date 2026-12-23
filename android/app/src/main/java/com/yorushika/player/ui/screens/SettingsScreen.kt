package com.yorushika.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import android.text.format.Formatter
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalContext
import com.yorushika.player.core.AppLanguage
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.SeekThumbPreset
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.playback.canDrawFloatingLyrics
import com.yorushika.player.playback.openAppDetailsSettings
import com.yorushika.player.playback.openOverlayPermissionSettings
import com.yorushika.player.ui.theme.AppFontMode
import com.yorushika.player.ui.theme.LocalAppFontMode
import com.yorushika.player.ui.theme.LocalOnChangeFontMode
import com.yorushika.player.ui.theme.LocalOnChangeTargetFps
import com.yorushika.player.ui.theme.LocalTargetFps
import com.yorushika.player.ui.theme.TARGET_FPS_OPTIONS
import com.yorushika.player.ui.components.SeekAppearancePreviewBar
import com.yorushika.player.ui.components.SeekThumbBadge
import com.yorushika.player.ui.theme.parseHexColorOrNull

private val PLAYED_COLOR_SWATCHES = listOf("#86563B", "#356D8B", "#873B53", "#97C8CF", "#A66336", "#E64A4F", "#F3E4A2")
private val REMAINING_COLOR_SWATCHES = listOf("#B8C8C5", "#DEDFD9", "#45474C", "#A8908D", "#405760", "#25407D", "#3B2B2E")

@Composable
fun SettingsScreen(
    state: PlayerUiState,
    onToggleRememberProgress: (Boolean) -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onCyclePortraitDefaultPage: () -> Unit,
    onCycleLyricFontScale: () -> Unit,
    onRefreshMetadata: () -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onToggleThemeEffects: (Boolean) -> Unit = {},
    onCyclePlaybackScene: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectSeekThumbPreset: (SeekThumbPreset) -> Unit = {},
    onSelectSeekCustomColors: (String, String) -> Unit = { _, _ -> },
    onResetSeekCustomColors: () -> Unit = {},
    onSetDefaultArtistPrefix: (String) -> Unit = {},
    onClearAudioCache: () -> Unit = {},
    onOpenHomeCarouselManager: () -> Unit = {},
    onAdvanced: () -> Unit = {},
    onTogether: () -> Unit = {},
    onImmersive: () -> Unit = {},
    onToggleDesktopLyrics: (Boolean) -> Unit = {},
    onToggleDesktopLyricsLock: (Boolean) -> Unit = {},
    onToggleDesktopLyricsTranslation: (Boolean) -> Unit = {},
    onNotifyStatus: (String) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var themeExpanded by remember { mutableStateOf(false) }
    var seekAppearanceExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }
    var editingPrefix by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

    val availableThemes = ThemePreset.visibleEntries(state.theme451Unlocked)

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_settings"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        item {
            TextButton(onAdvanced) { Text(strings.studio.advanced) }
            SettingsGroup(title = strings.groupPlayback) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.rememberProgressTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.rememberProgressSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.rememberProgress,
                        onCheckedChange = onToggleRememberProgress,
                        modifier = Modifier.testTag("settings_remember_progress"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
                SettingsDivider()
                SettingsNavRow(
                    title = strings.sleepTimerTitle,
                    subtitle = if (state.sleepTimerMinutes == 0) strings.sleepTimerOff else strings.formatSleepTimerMins(state.sleepTimerMinutes),
                    tag = "settings_sleep_timer",
                    onClick = onCycleSleepTimer,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.defaultPlaybackModeTitle,
                    subtitle = strings.playbackModeLabel(state.playbackMode),
                    tag = "settings_cycle_mode",
                    onClick = onCyclePlaybackMode,
                )
            }
        }

        item {
            SettingsGroup(title = strings.groupLyricsDisplay) {
                SettingsNavRow(
                    title = strings.portraitDefaultPageTitle,
                    subtitle = strings.portraitPageLabel(state.portraitDefaultPage),
                    tag = "settings_portrait_page",
                    onClick = onCyclePortraitDefaultPage,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.lyricFontSizeTitle,
                    subtitle = strings.lyricScaleLabel(state.lyricFontScale),
                    tag = "settings_lyric_size",
                    onClick = onCycleLyricFontScale,
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.studio.desktopLyrics,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.studio.desktopLyricsDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.creative.desktopLyricsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && !canDrawFloatingLyrics(context)) {
                                showOverlayPermissionDialog = true
                            } else {
                                onToggleDesktopLyrics(enable)
                            }
                        },
                        modifier = Modifier.testTag("settings_desktop_lyrics"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                    )
                }
                if (state.creative.desktopLyricsEnabled) {
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.creative.desktopLyricsLocked) strings.studio.desktopLyricsUnlock else strings.studio.desktopLyricsLock,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = state.creative.desktopLyricsLocked,
                            onCheckedChange = onToggleDesktopLyricsLock,
                            modifier = Modifier.testTag("settings_desktop_lyrics_lock"),
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.studio.desktopLyricsTranslation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = state.creative.desktopLyricsShowTranslation,
                            onCheckedChange = onToggleDesktopLyricsTranslation,
                            modifier = Modifier.testTag("settings_desktop_lyrics_translation"),
                        )
                    }
                }
            }
        }

        item {
            SettingsGroup(title = strings.groupLocalLibrary) {
                SettingsNavRow(
                    title = strings.refreshFlacTitle,
                    subtitle = strings.refreshFlacSubtitle,
                    tag = "settings_refresh_metadata",
                    onClick = onRefreshMetadata,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.defaultPrefixTitle,
                    subtitle = state.defaultArtistPrefix,
                    tag = "settings_default_prefix",
                    onClick = { editingPrefix = true },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.audioCacheTitle,
                    subtitle = "${Formatter.formatFileSize(context, state.audioCacheBytes)} · ${strings.clearCacheAction}",
                    tag = "settings_clear_audio_cache",
                    onClick = onClearAudioCache,
                )
            }
        }

        item {
            val fontMode = LocalAppFontMode.current
            val onChangeFontMode = LocalOnChangeFontMode.current
            val targetFps = LocalTargetFps.current
            val onChangeTargetFps = LocalOnChangeTargetFps.current
            SettingsGroup(title = strings.groupAppearance) {
                SettingsNavRow(
                    title = strings.studio.font,
                    subtitle = when (fontMode) {
                        AppFontMode.MINCHO -> "源流 / 源雲明朝（PC 同款）"
                        AppFontMode.SANS -> "现代无衬线黑体"
                    },
                    tag = "settings_font_mode",
                    onClick = {
                        onChangeFontMode(
                            if (fontMode == AppFontMode.MINCHO) AppFontMode.SANS else AppFontMode.MINCHO,
                        )
                    },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "目标帧率",
                    subtitle = when (targetFps) {
                        45 -> "45 fps（省电稳帧）"
                        120 -> "120 fps（高刷流畅，需屏幕支持）"
                        else -> "60 fps（默认标准）"
                    },
                    tag = "settings_target_fps",
                    onClick = {
                        val idx = TARGET_FPS_OPTIONS.indexOf(targetFps)
                        val next = TARGET_FPS_OPTIONS[(idx + 1) % TARGET_FPS_OPTIONS.size]
                        onChangeTargetFps(next)
                    },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "${strings.themeTitle} (${availableThemes.size})",
                    subtitle = state.themePreset.label,
                    tag = "settings_theme_entry",
                    onClick = { themeExpanded = !themeExpanded },
                )
                if (themeExpanded) {
                    availableThemes.forEach { preset ->
                        SettingsDivider()
                        val selected = state.themePreset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTheme(preset)
                                    themeExpanded = false
                                }
                                .padding(horizontal = 22.dp, vertical = 12.dp)
                                .testTag("theme_option_${preset.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    preset.previewColors.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = strings.selected,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                SettingsDivider()
                // M06 & M08: Progress slider thumb presets + custom played/remaining bar colors
                SettingsNavRow(
                    title = strings.seekThumbTitle,
                    subtitle = strings.seekThumbLabel(state.seekThumbPreset),
                    tag = "settings_seek_appearance",
                    onClick = { seekAppearanceExpanded = !seekAppearanceExpanded },
                )
                if (seekAppearanceExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SeekAppearancePreviewBar(
                            preset = state.seekThumbPreset,
                            playedColorHex = state.seekPlayedColorHex,
                            remainingColorHex = state.seekRemainingColorHex,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SeekThumbPreset.entries) { preset ->
                                FilterChip(
                                    selected = state.seekThumbPreset == preset,
                                    onClick = { onSelectSeekThumbPreset(preset) },
                                    label = { Text(strings.seekThumbLabel(preset)) },
                                    leadingIcon = {
                                        SeekThumbBadge(
                                            preset = preset,
                                            activeColor = MaterialTheme.colorScheme.primary,
                                            markTint = MaterialTheme.colorScheme.onSurface,
                                            size = 16.dp,
                                        )
                                    },
                                    modifier = Modifier.testTag("seek_preset_${preset.name}"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(strings.seekColorTitle, style = MaterialTheme.typography.labelLarge)
                            TextButton(
                                onClick = onResetSeekCustomColors,
                                modifier = Modifier.testTag("seek_color_reset"),
                            ) {
                                Text(strings.followThemeColor)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(strings.seekPlayedColorLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            PLAYED_COLOR_SWATCHES.forEach { hex ->
                                val swatchColor = parseHexColorOrNull(hex) ?: MaterialTheme.colorScheme.primary
                                val isSel = state.seekPlayedColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(if (isSel) 2.dp else 0.6.dp, if (isSel) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline, CircleShape)
                                        .clickable { onSelectSeekCustomColors(hex, state.seekRemainingColorHex) }
                                        .testTag("seek_played_$hex"),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(strings.seekRemainingColorLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            REMAINING_COLOR_SWATCHES.forEach { hex ->
                                val swatchColor = parseHexColorOrNull(hex) ?: MaterialTheme.colorScheme.outline
                                val isSel = state.seekRemainingColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(if (isSel) 2.dp else 0.6.dp, if (isSel) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline, CircleShape)
                                        .clickable { onSelectSeekCustomColors(state.seekPlayedColorHex, hex) }
                                        .testTag("seek_remaining_$hex"),
                                )
                            }
                        }
                    }
                }
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.themeEffects,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.themeEffectsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.themeEffectsEnabled,
                        onCheckedChange = onToggleThemeEffects,
                        modifier = Modifier.testTag("settings_theme_effects"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
                SettingsDivider()
                SettingsNavRow(
                    title = strings.playbackScene,
                    subtitle = strings.playbackSceneLabel(state.playbackScene),
                    tag = "settings_playback_scene",
                    onClick = onCyclePlaybackScene,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.homeCarouselTitle,
                    subtitle = strings.homeCarouselManage,
                    tag = "settings_home_carousel",
                    onClick = onOpenHomeCarouselManager,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = strings.languageTitle,
                    subtitle = state.appLanguage.label,
                    tag = "settings_language_entry",
                    onClick = { languageExpanded = !languageExpanded },
                )
                if (languageExpanded) {
                    AppLanguage.entries.forEach { lang ->
                        SettingsDivider()
                        val selected = state.appLanguage == lang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectLanguage(lang)
                                    languageExpanded = false
                                }
                                .padding(horizontal = 22.dp, vertical = 13.dp)
                                .testTag("language_option_${lang.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = strings.selected,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
        }
    }

    if (editingPrefix) {
        var draft by remember(state.defaultArtistPrefix) { mutableStateOf(state.defaultArtistPrefix) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { editingPrefix = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.defaultPrefixTitle, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(strings.defaultPrefixHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_prefix_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { editingPrefix = false }) { Text(strings.cancel) }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            onSetDefaultArtistPrefix(draft)
                            editingPrefix = false
                        },
                        modifier = Modifier.testTag("settings_prefix_save"),
                    ) { Text(strings.saveAction) }
                }
            }
        }
    }
    if (showOverlayPermissionDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { showOverlayPermissionDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.studio.desktopLyrics, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "需要授予「悬浮窗 / 显示在其他应用上层」权限。\n\n如果系统里悬浮窗开关呈灰色点不了（Android 13+ 对侧载 APK 的受限保护），请先点下方「应用详情」→ 右上角 ⋮（或页面底部）开启「允许受限设置」，再回来打开悬浮窗权限。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showOverlayPermissionDialog = false }) { Text(strings.cancel) }
                    TextButton(
                        onClick = {
                            showOverlayPermissionDialog = false
                            openAppDetailsSettings(context)
                        },
                    ) { Text("应用详情") }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            showOverlayPermissionDialog = false
                            openOverlayPermissionSettings(context)
                        },
                    ) { Text("悬浮窗设置") }
                }
            }
        }
    }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    )
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
