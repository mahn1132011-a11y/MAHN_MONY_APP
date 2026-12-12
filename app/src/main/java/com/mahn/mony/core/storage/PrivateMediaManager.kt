package com.mahn.mony.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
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

    fun createPrivateCameraOutput(accountId: String, prefix: String): Pair<File, Uri> {
        val dir = ensureVaultDir(accountId)
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun copyPickedAttachment(accountId: String, sourceUri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = ensureVaultDir(accountId)
                val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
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
