package com.salat.nabi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.concurrent.thread

/** Checks the public GitHub Releases page and offers a signed APK update. */
object AppUpdater {
    // Keep these values aligned with the new public repository URL.
    private const val REPO_OWNER = "mgabbadypro"
    private const val REPO_NAME = "Salat-AlNabi"
    private const val RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val MAX_APK_BYTES = 200L * 1024L * 1024L

    @Volatile private var waitingForInstallPermission = false

    fun check(activity: Activity) {
        thread(name = "app-update-check") {
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "SalatAlaNabi-Android-Updater")
                    connectTimeout = 8000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                }

                val release = try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) return@thread
                    JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                } finally {
                    connection.disconnect()
                }

                if (release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) return@thread

                val tag = release.optString("tag_name").removePrefix("v").trim()
                if (tag.isBlank()) return@thread

                val packageInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)
                val installedCode = PackageInfoCompat.getLongVersionCode(packageInfo)
                val releaseBody = release.optString("body")
                val releaseCode = Regex("(?m)^APP_VERSION_CODE=(\\d+)\\s*$")
                    .find(releaseBody)?.groupValues?.getOrNull(1)?.toLongOrNull()

                val updateAvailable = if (releaseCode != null) {
                    releaseCode > installedCode
                } else {
                    isNewer(tag, packageInfo.versionName ?: "1.0.0")
                }
                if (!updateAvailable) return@thread

                val assets = release.optJSONArray("assets") ?: return@thread
                var apkUrl: String? = null
                var apkDigest: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        apkDigest = asset.optString("digest").takeIf { it.startsWith("sha256:") }
                        break
                    }
                }
                val downloadUrl = apkUrl ?: return@thread
                val digest = apkDigest

                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        AlertDialog.Builder(activity)
                            .setTitle("تحديث جديد متوفر ($tag)")
                            .setMessage("يتوفر إصدار أحدث من تطبيق الصلاة على النبي ﷺ. هل تريد تحميله الآن؟")
                            .setPositiveButton("تحميل التحديث") { _, _ -> downloadAndInstall(activity, downloadUrl, digest) }
                            .setNegativeButton("لاحقاً", null)
                            .show()
                    }
                }
            } catch (_: Exception) {
                // Update checks are optional; network/API failures must never interrupt app use.
            }
        }
    }

    /** Called when the user returns from Android's unknown-app installation settings. */
    fun onResume(activity: Activity) {
        if (!waitingForInstallPermission) return
        waitingForInstallPermission = false
        if (canInstallPackages(activity)) {
            installPendingApk(activity)
        } else {
            Toast.makeText(activity, "لم يتم منح إذن تثبيت التحديث", Toast.LENGTH_LONG).show()
        }
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val latestParts = latest.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        val currentParts = current.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        for (i in 0 until maxOf(latestParts.size, currentParts.size)) {
            val latestPart = latestParts.getOrElse(i) { 0 }
            val currentPart = currentParts.getOrElse(i) { 0 }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return false
    }

    private fun downloadAndInstall(activity: Activity, urlString: String, expectedDigest: String?) {
        Toast.makeText(activity, "جاري تحميل التحديث...", Toast.LENGTH_SHORT).show()
        thread(name = "app-update-download") {
            try {
                val url = URL(urlString)
                require(url.protocol.equals("https", ignoreCase = true)) { "Insecure update URL" }
                require(url.host.equals("github.com", true) || url.host.endsWith(".githubusercontent.com", true)) {
                    "Unexpected update host"
                }

                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                }
                val apkFile = File(activity.cacheDir, "salat-update.apk")
                val tempFile = File(activity.cacheDir, "salat-update.apk.part")
                try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw IllegalStateException("Download failed: HTTP ${connection.responseCode}")
                    }
                    val contentLength = connection.contentLengthLong
                    require(contentLength <= 0L || contentLength <= MAX_APK_BYTES) { "APK is too large" }
                    connection.inputStream.use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_APK_BYTES) { "APK is too large" }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                } finally {
                    connection.disconnect()
                }

                require(tempFile.length() > 0L) { "Downloaded APK is empty" }
                if (expectedDigest != null) {
                    val actual = sha256(tempFile)
                    require(actual.equals(expectedDigest.removePrefix("sha256:"), true)) {
                        "APK checksum mismatch"
                    }
                }
                if (apkFile.exists()) apkFile.delete()
                check(tempFile.renameTo(apkFile)) { "Could not prepare APK" }

                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) requestPermissionOrInstall(activity)
                }
            } catch (_: Exception) {
                File(activity.cacheDir, "salat-update.apk.part").delete()
                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        Toast.makeText(activity, "فشل تحميل التحديث أو التحقق منه. حاول مرة أخرى.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun canInstallPackages(activity: Activity): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || activity.packageManager.canRequestPackageInstalls()

    private fun requestPermissionOrInstall(activity: Activity) {
        if (!canInstallPackages(activity)) {
            waitingForInstallPermission = true
            Toast.makeText(activity, "فعّل السماح بتثبيت التطبيقات من هذا المصدر، ثم ارجع للتطبيق", Toast.LENGTH_LONG).show()
            activity.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
            )
            return
        }
        installPendingApk(activity)
    }

    private fun installPendingApk(activity: Activity) {
        val apkFile = File(activity.cacheDir, "salat-update.apk")
        if (!apkFile.isFile || apkFile.length() == 0L) return
        try {
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(activity, "تعذر فتح مثبت التحديث. أعد المحاولة من فضلك.", Toast.LENGTH_LONG).show()
        }
    }
}
