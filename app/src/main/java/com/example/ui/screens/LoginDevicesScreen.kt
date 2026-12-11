package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.LoginDeviceSession
import com.example.data.local.PixgramPlatformKind
import com.example.ui.theme.PixgramTheme

@Composable
fun LoginDevicesScreen(
    deviceSessions: List<LoginDeviceSession>,
    isSignedIn: Boolean,
    currentUserLabel: String,
    onLogOutSelectedDevices: (Set<String>) -> Unit,
    onLogOutCurrentDevice: () -> Unit,
    onOpenWebPlatform: (() -> Unit)? = null,
    onOpenIosPlatform: (() -> Unit)? = null,
    onOpenSmartTvPlatform: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = PixgramTheme.palette
    val fallbackCurrentDevice = remember(currentUserLabel) {
        LoginDeviceSession(
            sessionId = "current_local",
            deviceId = "current_local",
            deviceName = AccountPreferencesStore.formatAndroidDeviceModel(Build.MANUFACTURER, Build.MODEL),
            platformLabel = "Android ${Build.VERSION.RELEASE} • Pixgram",
            accountUid = "",
            accountLabel = currentUserLabel.ifBlank { "Current Pixgram session" },
            lastActiveAtMillis = System.currentTimeMillis(),
            isCurrentDevice = true
        )
    }

    val currentDevice = remember(deviceSessions, fallbackCurrentDevice) {
        deviceSessions.firstOrNull { it.isCurrentDevice } ?: fallbackCurrentDevice
    }
    val otherDevices = remember(deviceSessions, currentDevice) {
        deviceSessions.filterNot { it.sessionId == currentDevice.sessionId || it.isCurrentDevice }
    }

    var selectedIds by remember(otherDevices) {
        val validIds = otherDevices.map { it.sessionId }.toSet()
        mutableStateOf(emptySet<String>().intersect(validIds))
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val allSelected = otherDevices.isNotEmpty() && selectedIds.size == otherDevices.size

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("login_devices_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.logins_on_devices_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        modifier = Modifier.testTag("login_devices_title")
                    )
                    Text(
                        text = stringResource(R.string.login_device_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "status_banner") {
                        androidx.compose.animation.AnimatedVisibility(visible = statusBanner != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.actionBlue.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_devices_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = statusBanner.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }

                    item(key = "this_device_header") {
                        Text(
                            text = stringResource(R.string.this_device_section_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.mutedInk,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    item(key = "this_device_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_devices_current_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(palette.actionBlue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhoneAndroid,
                                            contentDescription = currentDevice.deviceName,
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = currentDevice.deviceName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = palette.actionBlue.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.active_now_badge),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.actionBlue,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = currentDevice.platformLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk
                                        )
                                        Text(
                                            text = currentDevice.accountLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.ink.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isSignedIn) {
                                    OutlinedButton(
                                        onClick = {
                                            onLogOutCurrentDevice()
                                            statusBanner = "Logged out of this device."
                                        },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(0.9.dp, palette.hairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("login_device_logout_current_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                            contentDescription = null,
                                            tint = palette.badgeRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.log_out_action),
                                            color = palette.badgeRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onOpenWebPlatform != null || onOpenIosPlatform != null || onOpenSmartTvPlatform != null) {
                        item(key = "connect_platforms_card") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(0.75.dp, palette.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.platforms_section_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (onOpenWebPlatform != null) {
                                            OutlinedButton(
                                                onClick = onOpenWebPlatform,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("login_devices_open_web_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Language,
                                                    contentDescription = null,
                                                    tint = palette.actionBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Web", color = palette.ink, maxLines = 1)
                                            }
                                        }
                                        if (onOpenIosPlatform != null) {
                                            OutlinedButton(
                                                onClick = onOpenIosPlatform,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("login_devices_open_ios_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.PhoneIphone,
                                                    contentDescription = null,
                                                    tint = palette.ink,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("iOS App", color = palette.ink, maxLines = 1)
                                            }
                                        }
                                        if (onOpenSmartTvPlatform != null) {
                                            OutlinedButton(
                                                onClick = onOpenSmartTvPlatform,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("login_devices_open_tv_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Tv,
                                                    contentDescription = null,
                                                    tint = palette.actionBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Smart TV", color = palette.ink, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "other_devices_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.logins_on_other_devices_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("login_devices_other_header")
                                )
                                Text(
                                    text = stringResource(R.string.select_devices_to_log_out),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk,
                                    modifier = Modifier.testTag("login_devices_select_subtitle")
                                )
                            }
                            if (otherDevices.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        selectedIds = if (allSelected) {
                                            emptySet()
                                        } else {
                                            otherDevices.map { it.sessionId }.toSet()
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("login_devices_select_all_button")
                                ) {
                                    Text(
                                        text = if (allSelected) {
                                            stringResource(R.string.clear_selection_devices_action)
                                        } else {
                                            stringResource(R.string.select_all_action)
                                        },
                                        color = palette.actionBlue
                                    )
                                }
                            }
                        }
                    }

                    if (otherDevices.isEmpty()) {
                        item(key = "no_other_devices_empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(0.75.dp, palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_devices_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Devices,
                                        contentDescription = stringResource(R.string.no_other_device_logins_title),
                                        tint = palette.mutedInk,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.no_other_device_logins_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.no_other_device_logins_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                            }
                        }
                    } else {
                        items(otherDevices, key = { it.sessionId }) { session ->
                            val isChecked = session.sessionId in selectedIds
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChecked) palette.actionBlue.copy(alpha = 0.08f) else palette.surfaceElevated,
                                border = BorderStroke(
                                    width = if (isChecked) 1.25.dp else 0.75.dp,
                                    color = if (isChecked) palette.actionBlue else palette.hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedIds = if (isChecked) {
                                            selectedIds - session.sessionId
                                        } else {
                                            selectedIds + session.sessionId
                                        }
                                    }
                                    .testTag("login_device_row_${session.sessionId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) {
                                                selectedIds + session.sessionId
                                            } else {
                                                selectedIds - session.sessionId
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("login_device_checkbox_${session.sessionId}")
                                    )
                                    val platformKind = AccountPreferencesStore.detectDevicePlatformKind(session.platformLabel)
                                    val deviceIcon = when (platformKind) {
                                        PixgramPlatformKind.WEB -> Icons.Outlined.Language
                                        PixgramPlatformKind.IOS -> Icons.Outlined.PhoneIphone
                                        PixgramPlatformKind.SMART_TV -> Icons.Outlined.Tv
                                        null -> Icons.Outlined.PhoneAndroid
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = deviceIcon,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.deviceName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = session.platformLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.accountLabel} • ${
                                                AccountPreferencesStore.formatRelativeDeviceActivity(
                                                    session.lastActiveAtMillis
                                                )
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val logoutCount = selectedIds.size
                Button(
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            val toRemove = selectedIds
                            onLogOutSelectedDevices(toRemove)
                            selectedIds = emptySet()
                            statusBanner = "Logged out of ${toRemove.size} device(s)."
                        }
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.badgeRed,
                        contentColor = palette.overlayText
                    ),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("login_devices_logout_selected_button")
                ) {
                    Text(
                        text = if (logoutCount > 0) {
                            stringResource(R.string.log_out_selected_devices_action, logoutCount)
                        } else {
                            stringResource(R.string.log_out_action)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
