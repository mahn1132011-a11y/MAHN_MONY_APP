package com.mahn.mony.core.security

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionLockManager @Inject constructor() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _sessionLocked = MutableStateFlow(false)
    val sessionLocked: StateFlow<Boolean> = _sessionLocked.asStateFlow()
    private val _autoLogoutTriggered = MutableStateFlow(false)
    val autoLogoutTriggered: StateFlow<Boolean> = _autoLogoutTriggered.asStateFlow()

    private var lastActivityMs: Long = System.currentTimeMillis()
    private var lastPausedMs: Long? = null
    private var monitorJob: Job? = null
    private var isAuthenticated: Boolean = false
    private var autoLockSeconds: Int = 120
    private var autoLogoutMinutes: Int = 15

    fun configure(authenticated: Boolean, autoLockSeconds: Int, autoLogoutMinutes: Int) {
        this.isAuthenticated = authenticated
        this.autoLockSeconds = autoLockSeconds.coerceAtLeast(0)
        this.autoLogoutMinutes = autoLogoutMinutes.coerceAtLeast(0)
        if (!authenticated) {
            _sessionLocked.value = false
            monitorJob?.cancel()
        } else {
            markUserInteraction()
            startMonitor()
        }
    }

    fun markUserInteraction() { lastActivityMs = System.currentTimeMillis() }
    fun lockNow() { if (isAuthenticated) _sessionLocked.value = true }
    fun onAppBackgrounded() { if (isAuthenticated) lastPausedMs = System.currentTimeMillis() }

    fun onAppForegrounded() {
        if (!isAuthenticated) return
        val pausedAt = lastPausedMs ?: return
        val elapsedSec = (System.currentTimeMillis() - pausedAt) / 1000L
        if (autoLogoutMinutes > 0 && elapsedSec >= autoLogoutMinutes * 60L) {
            _autoLogoutTriggered.value = true
            isAuthenticated = false
        } else if (autoLockSeconds > 0 && elapsedSec >= autoLockSeconds) {
            _sessionLocked.value = true
        }
        lastPausedMs = null
    }

    fun clearSessionFlags() {
        _sessionLocked.value = false
        _autoLogoutTriggered.value = false
    }

    fun unlockSession() {
        _sessionLocked.value = false
        markUserInteraction()
    }

    private fun startMonitor() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isAuthenticated) {
                delay(5_000L)
                val idleMs = System.currentTimeMillis() - lastActivityMs
                if (autoLogoutMinutes > 0 && idleMs >= autoLogoutMinutes * 60_000L) {
                    _autoLogoutTriggered.value = true
                    isAuthenticated = false
                    break
                } else if (autoLockSeconds > 0 && idleMs >= autoLockSeconds * 1_000L) {
                    _sessionLocked.value = true
                }
            }
        }
    }

    companion object {
        fun computeLockoutDurationMs(failedAttempts: Int): Long = when {
            failedAttempts < 5 -> 0L
            failedAttempts in 5..7 -> 30_000L
            failedAttempts in 8..9 -> 120_000L
            else -> 300_000L
        }
    }
}
