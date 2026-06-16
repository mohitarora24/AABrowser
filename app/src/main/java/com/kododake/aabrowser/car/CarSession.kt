package com.kododake.aabrowser.car

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.car.app.CarApp
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Template
import androidx.core.bluetooth.BluetoothAdapterCompat
import androidx.core.bluetooth.BluetoothManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.kododake.aabrowser.MainActivity
import com.kododake.aabrowser.R
import com.kododake.aabrowser.data.BrowserPreferences

/**
 * Session class that handles Android Auto lifecycle and driving state.
 * When passenger mode is enabled, launches MainActivity.
 * When driver mode is detected, shows a restricted template.
 */
class CarSession(
    private val context: Context,
    screenManager: ScreenManager
) : Screen(screenManager) {

    private val TAG = "CarSession"

    override fun onDriveStateUpdated(driveState: Int) {
        super.onDriveStateUpdated(driveState)
        Log.d(TAG, "Drive state updated: $driveState")

        when (driveState) {
            CarApp.DRIVE_STATE_DRIVING -> {
                // Vehicle is moving - check passenger mode
                handleDrivingState()
            }
            CarApp.DRIVE_STATE_PARKED -> {
                // Vehicle is parked - allow full functionality
                launchMainActivity()
            }
        }
    }

    private fun handleDrivingState() {
        val prefs = BrowserPreferences
        val isPassengerModeEnabled = prefs.getPassengerModeEnabled(context)
        val isPassengerDetected = prefs.getPassengerModeDetected(context)

        Log.d(TAG, "Passenger mode enabled: $isPassengerModeEnabled, detected: $isPassengerDetected")

        if (isPassengerModeEnabled && isPassengerDetected) {
            // Passenger mode is enabled and passenger detected - launch MainActivity
            launchMainActivity()
        } else {
            // Driver mode - show restricted template
            showDriverWarning()
        }
    }

    /**
     * Detects if the user is likely a passenger by checking Bluetooth connections.
     * Returns true if connected to a car head unit (likely driving) or false if not connected (likely passenger).
     */
    private fun isPassengerDetected(): Boolean {
        return try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val connectedDevices = bluetoothManager.getConnectedDevices()

            // Check for car-specific Bluetooth profiles
            val hasCarAudio = connectedDevices.any { device ->
                device.type == BluetoothDevice.DEVICE_TYPE_CLASSIC ||
                device.type == BluetoothDevice.DEVICE_TYPE_LE
            }

            // If connected to car audio/head unit, likely driving (not passenger)
            // If not connected, likely passenger or not in car
            !hasCarAudio
        } catch (e: SecurityException) {
            // Permission not granted, default to passenger mode
            Log.w(TAG, "Bluetooth permission not granted, defaulting to passenger mode", e)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting Bluetooth state", e)
            // Default to passenger mode for safety
            true
        }
    }

    private fun launchMainActivity() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("launched_from_car", true)
        }
        context.startActivity(intent)
    }

    private fun showDriverWarning() {
        val screenManager = screenManager
        if (screenManager != null) {
            screenManager.push(
                DriverWarningScreen(
                    context,
                    screenManager,
                    "Passenger Mode Required",
                    "This app is designed for passenger use only. Please ensure you are not driving before using this app."
                )
            )
        }
    }

    override fun onCreatePane(): Pane {
        // Detect passenger state and store it
        val isPassenger = isPassengerDetected()
        BrowserPreferences.setPassengerModeDetected(context, isPassenger)
        Log.d(TAG, "Passenger detection result: $isPassenger")

        // Initial pane - check driving state
        val driveState = CarApp.getCarApp().driveState
        return when (driveState) {
            CarApp.DRIVE_STATE_DRIVING -> {
                handleDrivingState()
                createInitialPane()
            }
            CarApp.DRIVE_STATE_PARKED -> {
                launchMainActivity()
                createInitialPane()
            }
            else -> createInitialPane()
        }
    }

    private fun createInitialPane(): Pane {
        return Pane.Builder()
            .setTitle("AABrowser")
            .addItem(
                androidx.car.app.model.Item.Builder()
                    .setTitle("AABrowser")
                    .setDescription("Android Auto Browser")
                    .setIcon(
                        CarIcon(
                            IconCompat.createWithResource(context, R.drawable.computer_24),
                            CarIcon.APP_ICON
                        )
                    )
                    .setOnClickListener {
                        Log.d(TAG, "Item clicked - launching MainActivity")
                        launchMainActivity()
                    }
                    .build()
            )
            .build()
    }

    /**
     * DriverWarningScreen - Shows a warning when driver mode is active
     */
    class DriverWarningScreen(
        context: Context,
        screenManager: ScreenManager,
        private val title: String,
        private val message: String
    ) : Screen(screenManager) {

        override fun onGetTemplate(): Template {
            return PaneTemplate.Builder(
                Pane.Builder()
                    .setTitle(title)
                    .addItem(
                        androidx.car.app.model.Item.Builder()
                            .setTitle(message)
                            .setIcon(
                                CarIcon(
                                    IconCompat.createWithResource(context, R.drawable.ic_warning_red),
                                    CarIcon.APP_ICON
                                )
                            )
                            .build()
                    )
                    .build()
            )
                .setHeaderAction(Action.BACK)
                .build()
        }
    }
}
