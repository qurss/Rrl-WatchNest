package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class SharePackageFormat {
    APK,
    ZIP
}

object ApkShareHelper {
    private const val SHARE_DIR = "shared_apks"

    fun getAppVersionName(context: Context): String = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0" }

    suspend fun prepareAndShare(
        context: Context,
        format: SharePackageFormat
    ): Result<Unit> = runCatching {
        val appContext = context.applicationContext
        val versionName = getAppVersionName(appContext).replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val sharedFile = withContext(Dispatchers.IO) {
            val sourceApk = File(appContext.applicationInfo.sourceDir)
            require(sourceApk.exists() && sourceApk.length() > 0L) {
                "Uygulama APK dosyası okunamadı."
            }

            val dir = File(appContext.cacheDir, SHARE_DIR).apply {
                if (exists()) {
                    listFiles()?.forEach { runCatching { it.delete() } }
                } else {
                    mkdirs()
                }
            }

            val apkName = "WatchNest-v$versionName.apk"
            when (format) {
                SharePackageFormat.APK -> {
                    val outApk = File(dir, apkName)
                    sourceApk.copyTo(outApk, overwrite = true)
                    outApk
                }
                SharePackageFormat.ZIP -> {
                    val outZip = File(dir, "WatchNest-v$versionName.zip")
                    val crc = computeCrc32(sourceApk)
                    ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip))).use { zos ->
                        val entry = ZipEntry(apkName).apply {
                            method = ZipEntry.STORED
                            size = sourceApk.length()
                            compressedSize = sourceApk.length()
                            this.crc = crc
                        }
                        zos.putNextEntry(entry)
                        BufferedInputStream(FileInputStream(sourceApk)).use { input ->
                            input.copyTo(zos, bufferSize = 64 * 1024)
                        }
                        zos.closeEntry()
                    }
                    outZip
                }
            }
        }

        val authority = "${appContext.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(appContext, authority, sharedFile)
        val mimeType = when (format) {
            SharePackageFormat.APK -> "application/vnd.android.package-archive"
            SharePackageFormat.ZIP -> "application/zip"
        }
        val chooserTitle = when (format) {
            SharePackageFormat.APK -> "WatchNest APK Paylaş"
            SharePackageFormat.ZIP -> "WatchNest ZIP Paylaş"
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "WatchNest v$versionName")
            clipData = ClipData.newRawUri(sharedFile.name, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    private fun computeCrc32(file: File): Long {
        val crc = CRC32()
        val buf = ByteArray(64 * 1024)
        BufferedInputStream(FileInputStream(file)).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                crc.update(buf, 0, read)
            }
        }
        return crc.value
    }
}
