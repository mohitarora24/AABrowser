package com.kododake.aabrowser.car

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.car.app.CarContext
import androidx.car.app.CarContext.DRIVE_STATE_DRIVING
import androidx.car.app.CarContext.DRIVE_STATE_PARKED
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.*
import androidx.core.graphics.drawable.IconCompat
import com.kododake.aabrowser.MainActivity
import com.kododake.aabrowser.R
import com.kododake.aabrowser.data.BrowserPreferences

/**
 * Session class that handles Android Auto lifecycle.
 * Returns the MainCarScreen which manages the UI and passenger mode logic.
 */
class CarSession : Session() {
    private val TAG = "CarSession"

    override fun onCreateScreen(intent: Intent): Screen {
        return MainCarScreen(carContext)
    }

    override fun onDriveStateUpdated(driveState: Int) {
        super.onDriveStateUpdated(driveState)
        Log.d(TAG, "Drive state updated: $driveState")
        
        // The app is distraction-optimized and can handle driving state
        // The actual behavior is handled in MainCarScreen.onGetTemplate()
    }
}

/**
 * Main screen for the Car App.
 * Handles passenger mode detection and UI rendering.
 */
class MainCarScreen(carContext: CarContext) : Screen(carContext) {
    private val TAG = "MainCarScreen"

    override fun onGetTemplate(): Template {
        // Detect passenger state and store it
        val isPassenger = isPassengerDetected()
        BrowserPreferences.setPassengerModeDetected(carContext, isPassenger)
        Log.d(TAG, "Passenger detection result: $isPassenger")

        val prefs = BrowserPreferences
        val isPassengerModeEnabled = prefs.getPassengerModeEnabled(carContext)
        val driveState = carContext.driveState
        
        Log.d(TAG, "Drive state: $driveState, Passenger mode enabled: $isPassengerModeEnabled")
        
        // If passenger mode is enabled and passenger is detected, we can launch MainActivity on the phone.
        // Note: This launches the activity on the PHONE, not on the car screen.
        if (isPassengerModeEnabled && isPassenger) {
            launchMainActivity()
        }

        // Show appropriate UI based on driving state
        val row = if (driveState == DRIVE_STATE_DRIVING && !isPassengerModeEnabled) {
            // Driver mode - show warning
            Row.Builder()
                .setTitle("Passenger Mode Required")
                .addText("This app is designed for passenger use only. Please ensure you are not driving before using this app.")
                .setImage(
                    CarIcon.Builder(
                        IconCompat.createWithResource(carContext, R.drawable.ic_warning_red)
                    ).build()
                )
                .build()
        } else {
            // Passenger mode or parked - show normal UI
            Row.Builder()
                .setTitle("AABrowser")
                .addText("Android Auto Browser")
                .setImage(
                    CarIcon.Builder(
                        IconCompat.createWithResource(carContext, R.drawable.computer_24)
                    ).build()
                )
                .setOnClickListener {
                    Log.d(TAG, "Item clicked - launching MainActivity")
                    launchMainActivity()
                }
                .build()
        }

        val pane = Pane.Builder()
            .addRow(row)
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("AABrowser")
            .setHeaderAction(Action.APP_ICON)
            .build()
    }

    private fun launchMainActivity() {
        val intent = Intent(carContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("launched_from_car", true)
        }
        carContext.startActivity(intent)
    }

    /**
     * Detects if the user is likely a passenger by checking Bluetooth connections.
     * Returns true if NOT connected to a car head unit (likely passenger).
     */
    private fun isPassengerDetected(): Boolean {
        return try {
            val bluetoothManager = carContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            // Checking GATT profile as a proxy for connection state. 
            // In a real app, you might check A2DP or HEADSET profiles for car audio.
            val connectedDevices = bluetoothManager.getConnectedDevices(BluetoothProfile.GATT)

            val hasCarAudio = connectedDevices.any { device ->
                device.type == BluetoothDevice.DEVICE_TYPE_CLASSIC ||
                device.type == BluetoothDevice.DEVICE_TYPE_LE
            }

            // If connected to car audio/head unit, likely driving (not passenger)
            !hasCarAudio
        } catch (e: SecurityException) {
            Log.w(TAG, "Bluetooth permission not granted, defaulting to passenger mode", e)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting Bluetooth state", e)
            true
        }
    }

    private fun launchMainActivity() {
        val intent = Intent(carContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("launched_from_car", true)
        }
        carContext.startActivity(intent)
    }
}
