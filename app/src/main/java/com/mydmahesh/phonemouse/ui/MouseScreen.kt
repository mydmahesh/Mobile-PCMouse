package com.mydmahesh.phonemouse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mydmahesh.phonemouse.hid.MouseButton
import com.mydmahesh.phonemouse.hid.MouseHidController
import com.mydmahesh.phonemouse.hid.PairedHost

@Composable
fun MouseScreen(
    controller: MouseHidController,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onPairNewDevice: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header(connected = controller.connected)
            ConnectionCard(
                controller = controller,
                hasPermission = hasPermission,
                onRequestPermission = onRequestPermission,
                onEnableBluetooth = onEnableBluetooth,
                onPairNewDevice = onPairNewDevice,
            )
            if (controller.connected) {
                MouseControls(controller, Modifier.weight(1f))
                OutlinedButton(
                    onClick = controller::disconnect,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Disconnect")
                }
            } else {
                HowToConnect(controller, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Header(connected: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(17.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Mouse,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(27.dp),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                "Phone Mouse",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (connected) "Bluetooth HID mouse" else "A mouse for your computer",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val dotColor = if (connected) Color(0xFF71D9A2) else MaterialTheme.colorScheme.outline
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dotColor))
            Spacer(Modifier.height(4.dp))
            Text(
                if (connected) "LIVE" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ConnectionCard(
    controller: MouseHidController,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onPairNewDevice: () -> Unit,
) {
    val statusColor = if (controller.connected) Color(0xFF71D9A2) else MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (controller.connected) Icons.Default.CheckCircle else Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = statusColor,
                )
                Spacer(Modifier.width(10.dp))
                Text(controller.status, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (controller.connectingAddress != null) {
                    Spacer(Modifier.width(8.dp))
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            if (!controller.connected) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = when {
                            !hasPermission -> onRequestPermission
                            !controller.bluetoothEnabled -> onEnableBluetooth
                            else -> onPairNewDevice
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !hasPermission || !controller.bluetoothEnabled || controller.registered,
                    ) {
                        Icon(
                            when {
                                !hasPermission -> Icons.Default.SettingsBluetooth
                                !controller.bluetoothEnabled -> Icons.Default.Bluetooth
                                else -> Icons.AutoMirrored.Filled.BluetoothSearching
                            },
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                !hasPermission -> "Allow Bluetooth"
                                !controller.bluetoothEnabled -> "Turn on Bluetooth"
                                !controller.registered -> "Starting mouse mode…"
                                else -> "Pair a computer"
                            },
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (!hasPermission) onRequestPermission() else controller.initialize(true)
                        },
                        modifier = Modifier.weight(0.55f),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Bluetooth status")
                    }
                }
            }
        }
    }
}

@Composable
private fun HowToConnect(
    controller: MouseHidController,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PairedDevicesSection(controller)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Get connected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                HowToStep("1", "Tap Pair a computer and allow the system discoverability prompt.")
                HowToStep("2", "Pair Phone Mouse from your computer's Bluetooth settings.")
                HowToStep("3", "Return here, refresh Paired computers, then select your computer.")
                Text(
                    "No computer software or Wi-Fi connection needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PairedDevicesSection(controller: MouseHidController) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Paired computers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = controller::refreshPairedHosts) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Refresh")
            }
        }
        if (controller.pairedHosts.isEmpty()) {
            Text(
                "No paired devices found. Pair a computer in Bluetooth settings, then refresh this list.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
        } else {
            controller.pairedHosts.forEach { host -> PairedHostRow(host, controller) }
        }
    }
}

@Composable
private fun PairedHostRow(host: PairedHost, controller: MouseHidController) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.Computer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(host.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(host.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { controller.connect(host.address) },
                enabled = controller.registered && controller.connectingAddress == null,
            ) {
                Text(if (controller.connectingAddress == host.address) "Connecting…" else "Connect")
            }
        }
    }
}

@Composable
private fun HowToStep(number: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(27.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MouseControls(controller: MouseHidController, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Touchpad(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onMove = controller::move,
                onTap = { controller.click(MouseButton.LEFT) },
            )
            ScrollStrip(
                modifier = Modifier.width(62.dp).fillMaxHeight(),
                onScroll = controller::scroll,
            )
        }
        Row(
            Modifier.fillMaxWidth().height(72.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MouseButtonSurface("Left", MouseButton.LEFT, Modifier.weight(2f), controller)
            MouseButtonSurface("Middle", MouseButton.MIDDLE, Modifier.weight(1.2f), controller)
            MouseButtonSurface("Right", MouseButton.RIGHT, Modifier.weight(2f), controller)
        }
        Text(
            "Drag to move · tap to click · use the strip to scroll",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Touchpad(modifier: Modifier, onMove: (Float, Float) -> Unit, onTap: () -> Unit) {
    Surface(
        modifier = modifier.semantics {
            contentDescription = "Mouse touchpad. Drag to move the cursor or tap to click."
            role = Role.Button
            onClick(label = "Left click") {
                onTap()
                true
            }
        },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onTap) {
                    detectTapGestures(onTap = { onTap() })
                }
                .pointerInput(onMove) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onMove(dragAmount.x, dragAmount.y)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)) {
                    Icon(
                        Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(11.dp).size(24.dp),
                    )
                }
                Text("TOUCHPAD", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Drag to move · tap to click", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScrollStrip(modifier: Modifier, onScroll: (Float) -> Unit) {
    Card(
        modifier = modifier.semantics {
            contentDescription = "Mouse scroll strip. Swipe vertically to scroll."
            onClick(label = "Scroll down") {
                onScroll(48f)
                true
            }
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .pointerInput(onScroll) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        onScroll(dragAmount)
                    }
                }
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("⌃", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleLarge)
            Box(Modifier.width(3.dp).weight(1f).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
            Text("SCROLL", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Box(Modifier.width(3.dp).weight(1f).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
            Text("⌄", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun MouseButtonSurface(
    label: String,
    button: MouseButton,
    modifier: Modifier,
    controller: MouseHidController,
) {
    val onPress = { controller.setButton(button, true) }
    val onRelease = { controller.setButton(button, false) }
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                contentDescription = "$label mouse button"
                role = Role.Button
                onClick(label = "$label click") {
                    controller.click(button)
                    true
                }
            }
            .pointerInput(button, onPress, onRelease) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        try {
                            tryAwaitRelease()
                        } finally {
                            onRelease()
                        }
                    },
                )
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
        }
    }
}
