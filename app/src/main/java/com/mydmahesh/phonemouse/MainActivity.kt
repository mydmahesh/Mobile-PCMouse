package com.mydmahesh.phonemouse

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.mydmahesh.phonemouse.ui.MouseScreen
import com.mydmahesh.phonemouse.ui.PhoneMouseTheme

class MainActivity : ComponentActivity() {
    private val hidController: com.mydmahesh.phonemouse.hid.MouseHidController
        get() = ViewModelProvider(this)[MouseHidViewModel::class.java].controller
    private var hasConnectPermission by mutableStateOf(false)

    @SuppressLint("MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasConnectPermission = checkConnectPermission()
        setContent {
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasConnectPermission = granted
                hidController.initialize(granted)
            }
            val discoverabilityLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                hidController.onDiscoverabilityResult(result.resultCode)
            }
            val advertisePermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) requestDiscoverability(discoverabilityLauncher::launch)
                else hidController.onDiscoverabilityResult(0)
            }
            LaunchedEffect(Unit) {
                if (hasConnectPermission) hidController.initialize(hasConnectPermission = true)
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }
            }

            PhoneMouseTheme {
                MouseScreen(
                    controller = hidController,
                    hasPermission = hasConnectPermission,
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    },
                    onEnableBluetooth = {
                        if (hasConnectPermission) {
                            runCatching {
                                startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                            }.onFailure {
                                hidController.initialize(hasConnectPermission = true)
                            }
                        }
                    },
                    onPairNewDevice = {
                        if (hasConnectPermission) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.BLUETOOTH_ADVERTISE,
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                advertisePermissionLauncher.launch(Manifest.permission.BLUETOOTH_ADVERTISE)
                            } else {
                                requestDiscoverability(discoverabilityLauncher::launch)
                            }
                        }
                    },
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun onResume() {
        super.onResume()
        hasConnectPermission = checkConnectPermission()
        hidController.initialize(hasConnectPermission)
    }

    override fun onPause() {
        hidController.releaseAllButtons()
        super.onPause()
    }

    private fun checkConnectPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED

    private fun requestDiscoverability(launch: (Intent) -> Unit) {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_SECONDS)
        runCatching { launch(intent) }
            .onFailure { hidController.onDiscoverabilityResult(0) }
    }

    private companion object {
        const val DISCOVERABLE_SECONDS = 300
    }
}
