package com.ourspace.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.ourspace.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

data class AppReleaseInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val releaseNotes: String = "",
    val mandatory: Boolean = false
)

object UpdateManager {
    private val http = OkHttpClient()

    suspend fun checkForUpdate(): AppReleaseInfo? = runCatching {
        val snap = FirebaseFirestore.getInstance()
            .collection("app_config").document("android_release")
            .get().await()
        if (!snap.exists()) return null
        val code = (snap.getLong("versionCode") ?: 0L).toInt()
        if (code <= BuildConfig.VERSION_CODE) return null
        val url = snap.getString("apkUrl") ?: return null
        if (!url.startsWith("https://")) return null
        AppReleaseInfo(
            versionCode = code,
            versionName = snap.getString("versionName") ?: "",
            apkUrl = url,
            sha256 = snap.getString("sha256") ?: "",
            releaseNotes = snap.getString("releaseNotes") ?: "",
            mandatory = snap.getBoolean("mandatory") ?: false
        )
    }.getOrNull()

    suspend fun downloadAndVerify(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(dir, "ourspace-update.apk")
        val req = Request.Builder().url(release.apkUrl).build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("Download failed (${res.code})")
            val body = res.body ?: error("Empty response")
            val total = body.contentLength()
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            outFile.outputStream().use { out ->
                body.byteStream().use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        downloaded += read
                        if (total > 0) onProgress(downloaded.toFloat() / total.toFloat())
                    }
                }
            }
            if (release.sha256.isNotBlank()) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(release.sha256.trim(), ignoreCase = true)) {
                    outFile.delete()
                    error("SHA-256 checksum mismatch! Update aborted.")
                }
            }
        }
        outFile
    }

    fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
