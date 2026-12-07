package com.example.ui.screens

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PairedPcHostEntity
import com.example.protocol.HidCompatibilityProfile
import com.example.protocol.HidGamepadDescriptor
import com.example.protocol.PollingRatePreset
import com.example.protocol.TransportProtocolMode
import com.example.protocol.TransportTelemetryState
import com.example.ui.components.NeumorphicSegmentedPills
import com.example.ui.components.neumorphicRaised
import com.example.ui.components.neumorphicRecessed
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedOnlineGreen
import com.example.ui.theme.LocalHardwareAccent
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun PairingProtocolsScreen(
    telemetry: TransportTelemetryState,
    savedHosts: List<PairedPcHostEntity>,
    onSetProtocolMode: (TransportProtocolMode) -> Unit,
    onSetHidCompatibilityProfile: (HidCompatibilityProfile) -> Unit,
    onSetPollingPreset: (PollingRatePreset) -> Unit,
    onRegisterBluetoothHid: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onConnectBtHost: (String) -> Unit,
    onSaveAndConnectUdpHost: (String, String, Int, TransportProtocolMode) -> Unit,
    onSelectSavedHost: (PairedPcHostEntity) -> Unit,
    onDeleteSavedHost: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalHardwareAccent.current
    val scrollState = rememberScrollState()

    var hostNameInput by remember { mutableStateOf("Desktop Gaming PC") }
    var hostIpInput by remember(telemetry.udpTargetHostIp) {
        mutableStateOf(telemetry.udpTargetHostIp)
    }
    var hostPortInput by remember(telemetry.udpTargetPort) {
        mutableStateOf(telemetry.udpTargetPort.toString())
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshBluetooth()
    }

    val launchDiscoverableAndRegisterHid = {
        onRegisterBluetoothHid()
        try {
            val discoverableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
            }
            discoverableLauncher.launch(discoverableIntent)
        } catch (_: Exception) {
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshBluetooth()
        launchDiscoverableAndRegisterHid()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Transport Mode Selector Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val modes = TransportProtocolMode.entries
            NeumorphicSegmentedPills(
                options = modes.map { it.badge },
                selectedIndex = modes.indexOf(telemetry.protocolMode).coerceAtLeast(0),
                onSelect = { idx -> onSetProtocolMode(modes[idx]) }
            )
        }

        // 2. Native Android Bluetooth HID Gamepad Profile (iPadOS GCController & PC SDP)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .neumorphicRaised(
                                cornerRadius = 22.dp,
                                elevation = 4.dp,
                                accentFill = accent.primary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (telemetry.hidAppRegistered) {
                                Icons.Default.BluetoothConnected
                            } else {
                                Icons.Default.Bluetooth
                            },
                            contentDescription = "Bluetooth HID",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Bluetooth HID Gamepad (iPadOS GCController & PC)",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "'${telemetry.hidCompatibilityProfile.sdpDeviceName}' (VID 045E • PID 02FD) • ${if (telemetry.bluetoothDiscoverable) "VISIBLE TO iPAD" else "FORGET OLD ENTRY ON iPAD & TAP PAIR HID"}",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 11.sp,
                            color = if (telemetry.bluetoothDiscoverable) LedOnlineGreen else InkSecondary
                        )
                    }
                }

                // Refresh & Rescan Bluetooth State button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .neumorphicRaised(cornerRadius = 20.dp, elevation = 3.dp)
                        .clip(CircleShape)
                        .clickable {
                            onRefreshBluetooth()
                            onRegisterBluetoothHid()
                        }
                        .testTag("refresh_bt_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Bluetooth",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // iPadOS / Xbox Wireless HID vs PC Generic HID Descriptor Mode Selector
            val compatModes = HidCompatibilityProfile.entries
            NeumorphicSegmentedPills(
                options = compatModes.map { it.shortBadge },
                selectedIndex = compatModes.indexOf(telemetry.hidCompatibilityProfile).coerceAtLeast(0),
                onSelect = { idx -> onSetHidCompatibilityProfile(compatModes[idx]) }
            )

            // Runtime Bluetooth Permission, SDP Registration & 300s Discoverable Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .neumorphicRaised(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            accentFill = accent.primary
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            if (!telemetry.bluetoothPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                bluetoothPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_ADVERTISE,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            } else {
                                launchDiscoverableAndRegisterHid()
                            }
                        }
                        .testTag("register_bt_hid_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BluetoothConnected,
                            contentDescription = "Broadcast HID",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (telemetry.hidAppRegistered && telemetry.bluetoothDiscoverable) {
                                "VISIBLE ON iPAD"
                            } else {
                                "PAIR HID (300s)"
                            },
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.7.sp,
                            color = Color.White
                        )
                    }
                }

                // Explicit 300s Bluetooth Inquiry Visibility Trigger
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .neumorphicRaised(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            accentFill = if (telemetry.bluetoothDiscoverable) LedOnlineGreen else null
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            if (!telemetry.bluetoothPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                bluetoothPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_ADVERTISE,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            } else {
                                launchDiscoverableAndRegisterHid()
                            }
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("bt_discoverable_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Make Visible 300s",
                            tint = if (telemetry.bluetoothDiscoverable) Color.Black else accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (telemetry.bluetoothDiscoverable) "VISIBLE" else "300s SCAN",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (telemetry.bluetoothDiscoverable) Color.Black else InkPrimary
                        )
                    }
                }
            }

            // Combined Bonded + Nearby Discovered Bluetooth Hosts List (iPad / PC)
            val allBtHosts = remember(telemetry.pairedBtHosts, telemetry.nearbyBtHosts) {
                (telemetry.pairedBtHosts + telemetry.nearbyBtHosts).distinctBy { it.address }
            }

            if (allBtHosts.isNotEmpty() || telemetry.isScanningNearby) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "iPAD & BLUETOOTH HOSTS (${allBtHosts.size})",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = InkSecondary
                    )
                    if (telemetry.isScanningNearby) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BluetoothSearching,
                                contentDescription = "Scanning",
                                tint = accent.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "SCANNING NEARBY...",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = accent.primary
                            )
                        }
                    }
                }
                allBtHosts.forEach { btHost ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neumorphicRecessed(cornerRadius = 14.dp)
                            .clickable { onConnectBtHost(btHost.address) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = btHost.name,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = InkPrimary
                            )
                            Text(
                                text = "${if (btHost.isBonded) "BONDED" else "NEARBY"} • MAC ${btHost.address}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = InkSecondary
                            )
                        }
                        Text(
                            text = when {
                                btHost.isConnected -> "LINKED"
                                btHost.isBonded -> "CONNECT HID"
                                else -> "PAIR & CONNECT"
                            },
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (btHost.isConnected) LedOnlineGreen else accent.primary
                        )
                    }
                }
            }

            // USB/Bluetooth HID Descriptor Hex Inspector Box
            val activeDescriptorBytes = telemetry.hidCompatibilityProfile.descriptorBytes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neumorphicRecessed(cornerRadius = 14.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ACTIVE HID REPORT DESCRIPTOR (${telemetry.hidCompatibilityProfile.shortBadge} • ${activeDescriptorBytes.size} BYTES • REPORT ID 1)",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = InkSecondary
                )
                Text(
                    text = activeDescriptorBytes.joinToString(" ") {
                        "%02X".format(it.toInt() and 0xFF)
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    color = InkPrimary
                )
            }
        }

        // 3. Low-Latency Wi-Fi UDP Direct Bridge (IPTOS_LOWDELAY Socket)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphicRaised(cornerRadius = 24.dp, elevation = 6.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .neumorphicRaised(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            accentFill = accent.primary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiTethering,
                        contentDescription = "UDP Direct Bridge",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Ultra-Low Latency UDP Socket Bridge",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = InkPrimary
                    )
                    Text(
                        text = "Active Target: ${telemetry.udpTargetHostIp}:${telemetry.udpTargetPort} • DSCP Low-Delay (0x10)",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hostNameInput,
                    onValueChange = { hostNameInput = it },
                    label = { Text("PC Rig Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("host_name_input")
                )
                OutlinedTextField(
                    value = hostIpInput,
                    onValueChange = { hostIpInput = it },
                    label = { Text("PC Host IP") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("host_ip_input")
                )
                OutlinedTextField(
                    value = hostPortInput,
                    onValueChange = { hostPortInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .width(92.dp)
                        .testTag("host_port_input")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .neumorphicRaised(
                        cornerRadius = 22.dp,
                        elevation = 4.dp,
                        accentFill = accent.primary
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        val port = hostPortInput.toIntOrNull() ?: 27015
                        onSaveAndConnectUdpHost(
                            hostNameInput,
                            hostIpInput,
                            port,
                            telemetry.protocolMode
                        )
                    }
                    .testTag("apply_udp_target_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = "Connect UDP Host",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CONNECT",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                }
            }

            savedHosts.forEach { host ->
                val isCurrentTarget = host.hostAddress == telemetry.udpTargetHostIp &&
                    host.port == telemetry.udpTargetPort
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neumorphicRecessed(cornerRadius = 16.dp)
                        .then(
                            if (isCurrentTarget) {
                                Modifier.border(
                                    1.2.dp,
                                    accent.primary.copy(alpha = 0.65f),
                                    RoundedCornerShape(16.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectSavedHost(host) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Computer,
                            contentDescription = null,
                            tint = if (isCurrentTarget) accent.primary else InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = host.hostName,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = InkPrimary
                            )
                            Text(
                                text = "${host.hostAddress}:${host.port}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = InkSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentTarget) Icons.Default.Check else Icons.Default.Link,
                            contentDescription = if (isCurrentTarget) "Active" else "Connect",
                            tint = if (isCurrentTarget) LedOnlineGreen else accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (savedHosts.size > 1) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove Host",
                                tint = InkSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onDeleteSavedHost(host.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
