#!/usr/bin/env bash
set -e

mkdir -p gradle
mkdir -p app/src/main/res/values
mkdir -p app/src/main/java/com/mahn/mony/core/audio
mkdir -p app/src/main/java/com/mahn/mony/core/config
mkdir -p app/src/main/java/com/mahn/mony/core/security
mkdir -p app/src/main/java/com/mahn/mony/core/storage
mkdir -p app/src/main/java/com/mahn/mony/core/theme

cat << 'EOF_MAHN' > gradle.properties
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
EOF_MAHN

cat << 'EOF_MAHN' > settings.gradle.kts
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MAHN_MONY"
include(":app")
EOF_MAHN

cat << 'EOF_MAHN' > build.gradle.kts
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
EOF_MAHN

cat << 'EOF_MAHN' > gradle/libs.versions.toml
[versions]
agp = "8.13.0"
kotlin = "2.2.20"
ksp = "2.2.20-2.0.4"
coreKtx = "1.17.0"
lifecycle = "2.9.4"
activityCompose = "1.11.0"
composeBom = "2025.12.01"
navigationCompose = "2.9.6"
hilt = "2.57.2"
hiltNavigationCompose = "1.2.0"
room = "2.8.5"
datastore = "1.2.0"
coroutines = "1.10.2"
coil = "2.7.0"
kotlinxSerialization = "1.9.0"
junit = "4.13.2"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }

androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }

androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }

hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }
androidx-hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }

androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

coil-compose = { group = "io.coil-kt", name = "coil-compose", version.ref = "coil" }
junit = { group = "junit", name = "junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
EOF_MAHN

cat << 'EOF_MAHN' > app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.mahn.mony"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mahn.mony"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime-compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling-preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation-compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
EOF_MAHN

cat << 'EOF_MAHN' > app/proguard-rules.pro
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep class com.mahn.mony.data.local.db.** { *; }
-dontwarn kotlinx.serialization.**
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:name=".MahnMonyApp"
        android:allowBackup="false"
        android:fullBackupContent="false"
        android:icon="@android:drawable/sym_def_app_icon"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.MahnMony">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/values/strings.xml
<resources>
    <string name="app_name">MAHN_MONY</string>
</resources>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/values/colors.xml
<resources>
    <color name="luxury_obsidian">#FF090B10</color>
    <color name="luxury_gold">#FFD4AF37</color>
</resources>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/res/values/themes.xml
<resources>
    <style name="Theme.MahnMony" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">@color/luxury_obsidian</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/transparent</item>
    </style>
</resources>
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/config/AppMetadataConfig.kt
package com.mahn.mony.core.config

object AppMetadataConfig {
    const val APP_NAME = "MAHN_MONY"
    const val APP_VERSION = "1.0.0"
    const val LAUNCH_DATE = "11-11-2026"
    const val LAST_UPDATED_DATE = "12-12-2026"

    var showDeveloperPersonalInfo: Boolean = true

    const val DEVELOPER_NAME = "محمد أهيب النقشبندي"
    const val DEVELOPER_BIRTH_DATE = "11-3-2011"
    const val DEVELOPER_ORIGIN = "سريجة"
    const val DEVELOPER_LOCATION = "داريا البلد، دمشق، سوريا"

    const val USERNAME_EXACT_LENGTH = 6
    const val PASSWORD_EXACT_LENGTH = 4
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/security/PasswordHasher.kt
package com.mahn.mony.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(val hashBase64: String, val saltBase64: String)

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPassword(password: String, saltBase64: String = generateSaltBase64()): HashedPassword {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            HashedPassword(Base64.getEncoder().encodeToString(hashBytes), saltBase64)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(candidatePassword: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        val candidate = hashPassword(candidatePassword, storedSaltBase64)
        val a = Base64.getDecoder().decode(candidate.hashBase64)
        val b = Base64.getDecoder().decode(storedHashBase64)
        return MessageDigest.isEqual(a, b)
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/security/KeystoreCryptoManager.kt
package com.mahn.mony.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KeystoreCryptoManager @Inject constructor() {
    companion object {
        private const val KEY_ALIAS = "mahn_mony_master_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_LENGTH_BYTES = 12
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    fun decrypt(cipherBase64: String): String? {
        return try {
            val combined = Base64.getDecoder().decode(cipherBase64)
            if (combined.size <= IV_LENGTH_BYTES) return null
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val encrypted = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/security/SessionLockManager.kt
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
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/audio/SoundEffectManager.kt
package com.mahn.mony.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Singleton
class SoundEffectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var isSoundEnabled: Boolean = true
    @Volatile var volumeLevel: Float = 0.65f

    fun updateSettings(enabled: Boolean, volume: Float) {
        isSoundEnabled = enabled
        volumeLevel = volume.coerceIn(0f, 1f)
    }

    fun playStartupChime() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), 240, 1.6f) }
    }

    fun playSuccessChime() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(587.33, 880.0), 140, 2.0f) }
    }

    fun playErrorTone() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(311.13, 246.94), 150, 2.5f) }
    }

    private fun isSystemRingerMuted(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.ringerMode == AudioManager.RINGER_MODE_SILENT
        } catch (_: Exception) { false }
    }

    private fun playHarmonicSequence(frequenciesHz: DoubleArray, noteDurationMs: Int, overlapDecay: Float) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 44_100
            val samplesPerNote = (sampleRate * noteDurationMs) / 1000
            val pcmBuffer = ShortArray(samplesPerNote * frequenciesHz.size)
            val masterGain = 0.25f * volumeLevel.coerceIn(0f, 1f)

            frequenciesHz.forEachIndexed { noteIndex, freq ->
                val offset = noteIndex * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toFloat() / samplesPerNote
                    val envelope = sin(PI * progress).toFloat() * exp(-overlapDecay * progress)
                    val wave = sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * (freq * 2.0) * t) * 0.20
                    pcmBuffer[offset + i] = (wave * envelope * masterGain * Short.MAX_VALUE)
                        .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcmBuffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcmBuffer, 0, pcmBuffer.size)
            track.play()
            Thread.sleep((noteDurationMs * frequenciesHz.size + 120).toLong())
        } catch (_: Throwable) {
        } finally {
            try { track?.stop(); track?.release() } catch (_: Throwable) {}
        }
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/storage/PrivateMediaManager.kt
package com.mahn.mony.core.storage

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrivateMediaManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun ensureVaultDir(accountId: String): File {
        val root = File(context.filesDir, "private_vault")
        if (!root.exists()) root.mkdirs()
        val noMedia = File(root, ".nomedia")
        if (!noMedia.exists()) noMedia.createNewFile()
        val accountDir = File(root, accountId)
        if (!accountDir.exists()) accountDir.mkdirs()
        return accountDir
    }

    suspend fun saveProfileAvatar(accountId: String, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = ensureVaultDir(accountId)
                dir.listFiles { file -> file.name.startsWith("avatar_") }?.forEach { it.delete() }
                val dest = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@withContext null
                dest.absolutePath
            } catch (_: Exception) { null }
        }

    fun deleteAccountMedia(accountId: String) {
        val dir = File(File(context.filesDir, "private_vault"), accountId)
        if (dir.exists()) dir.deleteRecursively()
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/theme/ThemeCatalog.kt
package com.mahn.mony.core.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val arabicName: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val darkBackgroundHex: Long,
    val darkSurfaceHex: Long,
    val darkCardHex: Long,
    val lightBackgroundHex: Long,
    val lightSurfaceHex: Long,
    val lightCardHex: Long,
    val accentGlowHex: Long
) {
    BLACK_GOLD("الأسود والذهبي", "فخامة ملكية كلاسيكية", 0xFFD4AF37, 0xFFF3E5AB, 0xFF090A0F, 0xFF12141C, 0xFF191C26, 0xFFFAF7F0, 0xFFFFFFFF, 0xFFF4EFE4, 0xFFFFD700),
    NAVY_SILVER("الكحلي والفضي", "أناقة رسمية باردة", 0xFFC0C9D6, 0xFF6FA8DC, 0xFF071121, 0xFF0E1D36, 0xFF152847, 0xFFF2F5FA, 0xFFFFFFFF, 0xFFE6ECF5, 0xFFE3ECFA),
    ROYAL_PURPLE("البنفسجي الملكي", "إحساس ملوكي عميق", 0xFFC084FC, 0xFFE9B872, 0xFF12081F, 0xFF1D0E33, 0xFF281545, 0xFFF7F2FC, 0xFFFFFFFF, 0xFFEDE2FA, 0xFFD8B4FE),
    EMERALD_GREEN("الأخضر الزمردي", "نمو وثراء واستقرار", 0xFF10B981, 0xFFD4AF37, 0xFF041712, 0xFF09261E, 0xFF10362B, 0xFFF0FAF6, 0xFFFFFFFF, 0xFFE0F4EC, 0xFF34D399),
    RED_BLACK("الأحمر والأسود", "قوة وحضور جريء", 0xFFEF4444, 0xFFF59E0B, 0xFF0F0709, 0xFF1C0D11, 0xFF291319, 0xFFFDF2F2, 0xFFFFFFFF, 0xFFFAE2E2, 0xFFF87171),
    WHITE_GOLD("الأبيض والذهبي", "صفاء ونقاء فاخر", 0xFFB8860B, 0xFFD4AF37, 0xFF161512, 0xFF211F1B, 0xFF2C2923, 0xFFFFFEFB, 0xFFFFFFFF, 0xFFF9F4E8, 0xFFE5C158),
    LUXURY_BLUE("الأزرق الفاخر", "ثقة مالية عالية", 0xFF38BDF8, 0xFF818CF8, 0xFF051324, 0xFF0B203B, 0xFF122C4F, 0xFFF0F7FF, 0xFFFFFFFF, 0xFFE0EEFF, 0xFF7DD3FC),
    COSMIC_SPACE("الثيم الفضائي", "سديم كوني متوهج", 0xFF22D3EE, 0xFFA855F7, 0xFF050414, 0xFF0E0B29, 0xFF181340, 0xFFF3F4FC, 0xFFFFFFFF, 0xFFE5E7FA, 0xFF67E8F9),
    CINEMATIC("الثيم السينمائي", "تباين درامي ذهبي ونيون", 0xFFF59E0B, 0xFF14B8A6, 0xFF07090E, 0xFF111520, 0xFF1A2030, 0xFFF5F6F8, 0xFFFFFFFF, 0xFFE9ECF2, 0xFFFBBF24),
    ROSE_BRONZE("البرونزي الوردي", "دفء معدني راقٍ", 0xFFE8A09A, 0xFFD97706, 0xFF170D0E, 0xFF241618, 0xFF332023, 0xFFFDF5F4, 0xFFFFFFFF, 0xFFF8E7E5, 0xFFF5B7B1),
    OBSIDIAN_TEAL("الفيروزي الداكن", "توازن عصري هادئ", 0xFF2DD4BF, 0xFF38BDF8, 0xFF071417, 0xFF0D2126, 0xFF143038, 0xFFF0FBFA, 0xFFFFFFFF, 0xFFDEF5F2, 0xFF5EEAD4),
    DESERT_AMBER("العنبر الصحراوي", "أصالة شرقية دافئة", 0xFFF59E0B, 0xFFEA580C, 0xFF160E06, 0xFF24180B, 0xFF332210, 0xFFFFF8EE, 0xFFFFFFFF, 0xFFFCEDD7, 0xFFFCD34D)
}

enum class ThemeAppearanceMode(val arabicName: String) { SYSTEM("تلقائي حسب الهاتف"), DARK("الوضع الليلي"), LIGHT("الوضع النهاري") }
enum class BackgroundStyle(val arabicName: String) { RADIAL_GLOW("توهج سينمائي"), METALLIC_MESH("شبكة معدنية ثلاثية الأبعاد"), STARFIELD("نجوم فضائية"), SOLID_CLEAN("لون نقي هادئ") }
enum class CardVisualStyle(val arabicName: String) { METALLIC_3D("بطاقات معدنية 3D"), GLASSMORPHIC("زجاجية شفافة"), LUXURY_BORDERED("محددة بإطار ذهبي"), SOFT_ELEVATED("بارزة ناعمة") }
enum class BalanceDisplayMode(val arabicName: String) { FULL("عرض كامل للأرصدة"), COMPACT("عرض مختصر"), HIDDEN("إخفاء الأرصدة (••••)") }
enum class AnimationIntensity(val arabicName: String) { CINEMATIC_3D("حركات ثلاثية الأبعاد كاملة"), BALANCED("حركات متوازنة"), MINIMAL("حركات خفيفة") }
enum class IconPackStyle(val arabicName: String) { FILLED_3D("أيقونات ثلاثية الأبعاد"), OUTLINED_GOLD("أيقونات بخطوط أنيقة"), MINIMAL("أيقونات مبسطة") }
enum class DashboardSection(val arabicName: String) {
    BALANCE_SUMMARY("ملخص الأرصدة والعملات"),
    QUICK_ACTIONS("الإجراءات السريعة"),
    WALLETS_OVERVIEW("المحافظ المالية"),
    BUDGETS_AND_GOALS("الميزانيات والأهداف"),
    RECENT_ACTIVITY("النشاط المالي الأخير")
}

data class MahnMonyPalette(
    val themeId: AppThemeId,
    val isDark: Boolean,
    val primary: Color,
    val secondary: Color,
    val accentGlow: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val incomeGreen: Color,
    val expenseRed: Color
)

fun AppThemeId.toPalette(isDark: Boolean): MahnMonyPalette {
    val primary = Color(primaryHex)
    val secondary = Color(secondaryHex)
    val glow = Color(accentGlowHex)
    return if (isDark) {
        MahnMonyPalette(this, true, primary, secondary, glow, Color(darkBackgroundHex), Color(darkSurfaceHex), Color(darkCardHex), Color(0xFFF8FAFC), Color(0xFFA6B0C3), primary.copy(alpha = 0.28f), Color(0xFF22C55E), Color(0xFFEF4444))
    } else {
        MahnMonyPalette(this, false, primary, secondary, glow, Color(lightBackgroundHex), Color(lightSurfaceHex), Color(lightCardHex), Color(0xFF111827), Color(0xFF4B5563), primary.copy(alpha = 0.35f), Color(0xFF16A34A), Color(0xFFDC2626))
    }
}
EOF_MAHN

cat << 'EOF_MAHN' > app/src/main/java/com/mahn/mony/core/theme/MahnMonyTheme.kt
package com.mahn.mony.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

data class MahnMonyUiConfig(
    val themeId: AppThemeId = AppThemeId.BLACK_GOLD,
    val appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.DARK,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.RADIAL_GLOW,
    val cardStyle: CardVisualStyle = CardVisualStyle.METALLIC_3D,
    val balanceDisplayMode: BalanceDisplayMode = BalanceDisplayMode.FULL,
    val animationIntensity: AnimationIntensity = AnimationIntensity.CINEMATIC_3D,
    val iconPackStyle: IconPackStyle = IconPackStyle.FILLED_3D,
    val sectionOrder: List<DashboardSection> = DashboardSection.entries
)

val LocalMahnPalette = staticCompositionLocalOf { AppThemeId.BLACK_GOLD.toPalette(isDark = true) }
val LocalMahnUiConfig = staticCompositionLocalOf { MahnMonyUiConfig() }

private val ArabicTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
)

@Composable
fun MahnMonyTheme(uiConfig: MahnMonyUiConfig = MahnMonyUiConfig(), content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (uiConfig.appearanceMode) {
        ThemeAppearanceMode.DARK -> true
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.SYSTEM -> systemDark
    }
    val palette = uiConfig.themeId.toPalette(isDark = useDark)
    val colorScheme = if (useDark) {
        darkColorScheme(primary = palette.primary, onPrimary = Color(0xFF0A0A0A), secondary = palette.secondary, onSecondary = Color(0xFF0A0A0A), background = palette.background, onBackground = palette.textPrimary, surface = palette.surface, onSurface = palette.textPrimary, surfaceVariant = palette.card, onSurfaceVariant = palette.textSecondary, outline = palette.border, error = palette.expenseRed)
    } else {
        lightColorScheme(primary = palette.primary, onPrimary = Color.White, secondary = palette.secondary, onSecondary = Color.Black, background = palette.background, onBackground = palette.textPrimary, surface = palette.surface, onSurface = palette.textPrimary, surfaceVariant = palette.card, onSurfaceVariant = palette.textSecondary, outline = palette.border, error = palette.expenseRed)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalMahnPalette provides palette, LocalMahnUiConfig provides uiConfig) {
        MaterialTheme(colorScheme = colorScheme, typography = ArabicTypography, content = content)
    }
}
EOF_MAHN

echo "✅ اكتمل part1.sh بنجاح"
