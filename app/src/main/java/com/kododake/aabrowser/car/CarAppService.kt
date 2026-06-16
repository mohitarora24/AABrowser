package com.kododake.aabrowser.car

import android.content.Context
import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Session

/**
 * CarAppService for Android Auto integration.
 * This service allows the app to be visible in Android Auto even when driving.
 * It handles driving state changes and delegates to MainActivity for passenger mode.
 */
class CarAppService : CarAppService() {
    override fun onCreateSession(screenManager: androidx.car.app.screen.ScreenManager): Session {
        return CarSession(this, screenManager)
    }
}
