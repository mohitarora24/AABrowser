package com.kododake.aabrowser.car

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/**
 * CarAppService for Android Auto integration.
 * This service allows the app to be visible in Android Auto even when driving.
 * It handles driving state changes and delegates to MainActivity for passenger mode.
 */
class CarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return CarSession()
    }
}
