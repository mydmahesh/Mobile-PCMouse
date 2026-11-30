package com.mydmahesh.phonemouse.hid

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executor

/** Owns the Bluetooth HID profile proxy for the lifetime of the app process. */
class MouseHidController(context: Context) {
    private val applicationContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { command ->
        if (Looper.myLooper() == Looper.getMainLooper()) command.run() else mainHandler.post(command)
    }
    private val encoder = MouseReportEncoder()
    private val bluetoothManager = applicationContext.getSystemService(BluetoothManager::class.java)

    var status by mutableStateOf("Allow Bluetooth access to get started.")
        private set
    var registered by mutableStateOf(false)
        private set
    var connected by mutableStateOf(false)
        private set
    var connectingAddress by mutableStateOf<String?>(null)
        private set
    var pairedHosts by mutableStateOf(emptyList<PairedHost>())
        private set
    var bluetoothEnabled by mutableStateOf(false)
        private set

    private var adapter: BluetoothAdapter? = null
    private var hidDevice: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private var profileRequested = false
    private var profileGeneration = 0
    private var receiverRegistered = false
    private var closed = false

    private val adapterStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (closed || intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> {
                    bluetoothEnabled = false
                    clearProfile()
                    clearConnectionState()
                    pairedHosts = emptyList()
                    status = "Turn on Bluetooth to connect your computer."
                }
                BluetoothAdapter.STATE_ON -> {
                    bluetoothEnabled = true
                    initialize(hasConnectPermission = true)
                }
                BluetoothAdapter.STATE_TURNING_ON -> status = "Turning on Bluetooth…"
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun hidCallback(requestId: Int) = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, isRegistered: Boolean) {
            if (closed || requestId != profileGeneration) return
            if (Looper.myLooper() != Looper.getMainLooper()) {
                mainExecutor.execute { onAppStatusChanged(pluggedDevice, isRegistered) }
                return
            }
            registered = isRegistered
            if (isRegistered) {
                refreshPairedHosts()
                status = if (connected) status else "Ready to pair with your computer."
            } else {
                encoder.releaseAllButtons()
                connected = false
                connectedDevice = null
                connectingAddress = null
                status = "Bluetooth mouse service is not registered."
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            if (closed || requestId != profileGeneration) return
            if (Looper.myLooper() != Looper.getMainLooper()) {
                mainExecutor.execute { onConnectionStateChanged(device, state) }
                return
            }
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedDevice = device
                    connected = true
                    connectingAddress = null
                    status = "Connected to ${deviceLabel(device)}."
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    connectingAddress = device.address
                    status = "Connecting to ${deviceLabel(device)}…"
                }
                BluetoothProfile.STATE_DISCONNECTED, BluetoothProfile.STATE_DISCONNECTING -> {
                    if (connectedDevice?.address == device.address || connectingAddress == device.address) {
                        encoder.releaseAllButtons()
                        connectedDevice = null
                        connected = false
                        connectingAddress = null
                        status = "Disconnected. Pair again or choose a paired computer."
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun initialize(hasConnectPermission: Boolean) {
        if (closed) return
        if (!hasConnectPermission) {
            clearProfile()
            clearConnectionState()
            pairedHosts = emptyList()
            bluetoothEnabled = false
            status = "Bluetooth permission is needed to use the mouse."
            return
        }
        try {
            registerAdapterStateReceiver()
            adapter = bluetoothManager.adapter
            val bluetoothAdapter = adapter
            if (bluetoothAdapter == null) {
                clearProfile()
                clearConnectionState()
                bluetoothEnabled = false
                status = "This device does not have Bluetooth."
                return
            }
            bluetoothEnabled = bluetoothAdapter.isEnabled
            if (!bluetoothEnabled) {
                clearProfile()
                clearConnectionState()
                status = "Turn on Bluetooth to connect your computer."
                return
            }
            refreshPairedHosts()
            if (profileRequested) return
            profileRequested = true
            val requestId = ++profileGeneration
            val requestAccepted = bluetoothAdapter.getProfileProxy(
                applicationContext,
                profileListener(requestId),
                BluetoothProfile.HID_DEVICE,
            )
            if (!requestAccepted) {
                profileRequested = false
                profileGeneration++
                status = "Bluetooth mouse mode is unavailable on this device."
            } else {
                status = "Starting Bluetooth mouse mode…"
            }
        } catch (_: SecurityException) {
            clearProfile()
            clearConnectionState()
            bluetoothEnabled = false
            status = "Bluetooth permission is needed to use the mouse."
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerAdapterStateReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            applicationContext.registerReceiver(adapterStateReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            applicationContext.registerReceiver(adapterStateReceiver, filter, null, mainHandler)
        }
        receiverRegistered = true
    }

    fun onDiscoverabilityResult(durationSeconds: Int) {
        status = if (durationSeconds > 0) {
            "Phone Mouse is discoverable for up to 5 minutes. Add it from your computer's Bluetooth settings."
        } else {
            "Discoverability was not enabled. Tap Pair a computer and allow the system prompt."
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedHosts() {
        if (closed) return
        try {
            pairedHosts = adapter?.bondedDevices.orEmpty()
                .map { device ->
                    val displayName = try {
                        device.name?.takeIf(String::isNotBlank) ?: device.address
                    } catch (_: SecurityException) {
                        device.address
                    }
                    PairedHost(device.address, displayName)
                }
                .sortedBy(PairedHost::displayName)
        } catch (_: SecurityException) {
            clearProfile()
            clearConnectionState()
            pairedHosts = emptyList()
            bluetoothEnabled = false
            status = "Bluetooth permission was revoked. Allow it again to continue."
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String) {
        if (closed || !registered) {
            status = "Wait until Bluetooth mouse mode is ready."
            return
        }
        try {
            val device = adapter?.bondedDevices?.firstOrNull { it.address == address }
            if (device == null) {
                refreshPairedHosts()
                status = "That computer is no longer paired. Refresh the paired-device list."
                return
            }
            connectingAddress = address
            status = "Connecting to ${deviceLabel(device)}…"
            if (hidDevice?.connect(device) != true) {
                connectingAddress = null
                status = "Could not start the connection. Try pairing from your computer instead."
            }
        } catch (_: SecurityException) {
            connectingAddress = null
            status = "Bluetooth permission was revoked. Allow it again to connect."
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (closed) return
        val device = connectedDevice ?: return
        releaseAllButtons()
        try {
            if (hidDevice?.disconnect(device) != true) {
                status = "Could not disconnect. Turn Bluetooth off on the computer to retry."
            }
        } catch (_: SecurityException) {
            status = "Bluetooth permission was revoked."
        }
    }

    @SuppressLint("MissingPermission")
    fun click(button: MouseButton) {
        if (!connected) return
        send(encoder.setButton(button, true))
        send(encoder.setButton(button, false))
    }

    @SuppressLint("MissingPermission")
    fun setButton(button: MouseButton, pressed: Boolean) {
        if (!connected) return
        send(encoder.setButton(button, pressed))
    }

    @SuppressLint("MissingPermission")
    fun move(deltaX: Float, deltaY: Float) {
        if (!connected) return
        encoder.move(deltaX, deltaY)?.let(::send)
    }

    @SuppressLint("MissingPermission")
    fun scroll(deltaY: Float) {
        if (!connected) return
        encoder.scroll(deltaY)?.let(::send)
    }

    @SuppressLint("MissingPermission")
    fun releaseAllButtons() {
        if (!connected) return
        encoder.releaseAllButtons()?.let(::send)
    }

    @SuppressLint("MissingPermission")
    private fun send(report: ByteArray) {
        val host = connectedDevice ?: return
        try {
            if (hidDevice?.sendReport(host, REPORT_ID, report) != true) {
                status = "Could not send a mouse report. Reconnect your computer."
            }
        } catch (_: SecurityException) {
            status = "Bluetooth permission was revoked."
        }
    }

    @SuppressLint("MissingPermission")
    private fun deviceLabel(device: BluetoothDevice): String = try {
        device.name?.takeIf(String::isNotBlank) ?: device.address
    } catch (_: SecurityException) {
        device.address
    }

    fun close() {
        if (closed) return
        releaseAllButtons()
        closed = true
        clearProfile()
        clearConnectionState()
        if (receiverRegistered) {
            runCatching { applicationContext.unregisterReceiver(adapterStateReceiver) }
            receiverRegistered = false
        }
    }

    private fun clearConnectionState() {
        encoder.releaseAllButtons()
        connected = false
        connectedDevice = null
        connectingAddress = null
    }

    @SuppressLint("MissingPermission")
    private fun clearProfile() {
        val profile = hidDevice
        hidDevice = null
        registered = false
        profileRequested = false
        profileGeneration++
        if (profile != null) {
            runCatching { profile.unregisterApp() }
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, profile) }
        }
    }

    private fun profileListener(requestId: Int) = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            mainExecutor.execute { handleServiceConnected(profile, proxy, requestId) }
        }

        override fun onServiceDisconnected(profile: Int) {
            mainExecutor.execute { handleServiceDisconnected(profile, requestId) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleServiceConnected(profile: Int, proxy: BluetoothProfile, requestId: Int) {
        if (closed || profile != BluetoothProfile.HID_DEVICE ||
            requestId != profileGeneration || !profileRequested
        ) {
            closeStaleProfile(profile, proxy)
            return
        }
        hidDevice = proxy as? BluetoothHidDevice
        val device = hidDevice
        if (device == null) {
            profileRequested = false
            profileGeneration++
            status = "Bluetooth mouse mode is unavailable on this device."
            return
        }
        try {
            val accepted = device.registerApp(
                BluetoothHidDeviceAppSdpSettings(
                    DEVICE_NAME,
                    "Use your phone as a Bluetooth mouse",
                    "Phone Mouse",
                    BluetoothHidDevice.SUBCLASS1_MOUSE,
                    MOUSE_REPORT_DESCRIPTOR,
                ),
                null,
                null,
                mainExecutor,
                hidCallback(requestId),
            )
            if (accepted) {
                status = "Registering Bluetooth mouse mode…"
            } else {
                clearProfile()
                status = "Could not register Bluetooth mouse mode. Tap Refresh to try again."
            }
        } catch (_: SecurityException) {
            clearProfile()
            status = "Bluetooth permission was revoked. Allow it again to continue."
        }
    }

    private fun handleServiceDisconnected(profile: Int, requestId: Int) {
        if (profile != BluetoothProfile.HID_DEVICE || closed || requestId != profileGeneration) return
        hidDevice = null
        profileRequested = false
        profileGeneration++
        registered = false
        encoder.releaseAllButtons()
        connected = false
        connectedDevice = null
        connectingAddress = null
        status = "Bluetooth mouse mode stopped. Tap Refresh to reconnect."
    }

    private fun closeStaleProfile(profile: Int, proxy: BluetoothProfile) {
        (proxy as? BluetoothHidDevice)?.let {
            runCatching { adapter?.closeProfileProxy(profile, it) }
        }
    }

    companion object {
        private const val REPORT_ID = 0
        private const val DEVICE_NAME = "Phone Mouse"

        private val MOUSE_REPORT_DESCRIPTOR = byteArrayOf(
            0x05, 0x01, 0x09, 0x02, 0xA1.toByte(), 0x01, 0x09, 0x01, 0xA1.toByte(), 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01,
            0x95.toByte(), 0x03, 0x75, 0x01, 0x81.toByte(), 0x02,
            0x95.toByte(), 0x01, 0x75, 0x05, 0x81.toByte(), 0x03,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
            0x15, 0x81.toByte(), 0x25, 0x7F, 0x75, 0x08, 0x95.toByte(), 0x03,
            0x81.toByte(), 0x06, 0xC0.toByte(), 0xC0.toByte(),
        )
    }
}

data class PairedHost(val address: String, val displayName: String)
