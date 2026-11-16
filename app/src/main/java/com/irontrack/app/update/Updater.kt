package com.irontrack.app.update

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/** What the update banner should show. */
sealed interface UpdateState {
    data object Idle : UpdateState
    /** A newer version exists, but the user has not allowed IronTrack to install apps yet. */
    data class NeedsPermission(val version: String) : UpdateState
    data class Downloading(val version: String) : UpdateState
    /** Waiting for the system install dialog. */
    data class Installing(val version: String) : UpdateState
    /** Downloaded and verified, but not installed (the dialog was dismissed or could not be shown). */
    data class ReadyToInstall(val version: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Self-updater. Every push to `main` publishes a signed APK as a GitHub Release
 * (.github/workflows/release.yml). When the app comes to the foreground, this class asks the
 * GitHub API for the latest release and, if its version code is higher than the installed one,
 * downloads the APK, verifies it and hands it to the system installer.
 *
 * Safety checks:
 * - Only HTTPS, and the APK must come from this repository's release download URL.
 * - The file's SHA-256 must match the digest GitHub reports for the asset, and its size is capped.
 * - The APK's package name and version code must match what the release announced.
 * - Android itself refuses an update that is not signed with the same key as the installed app.
 *
 * Debug builds never update themselves (they are signed with a different key).
 */
class Updater(private val app: Application) {

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var lastCheck = Long.MIN_VALUE / 2
    private var downloadedApk: File? = null

    private val enabled = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0

    /** Called from the activity's onResume. Checks at most once per [CHECK_INTERVAL_MS]. */
    fun onResume() {
        if (!enabled || job?.isActive == true) return
        when (_state.value) {
            // The user may be coming back from the "install unknown apps" settings screen.
            is UpdateState.NeedsPermission -> if (canInstall()) checkAndInstall()
            UpdateState.Idle, is UpdateState.Failed ->
                if (SystemClock.elapsedRealtime() - lastCheck > CHECK_INTERVAL_MS) checkAndInstall()
            else -> Unit
        }
    }

    /** Banner action: retry after a failure, or reopen the install dialog. */
    fun retry() {
        if (job?.isActive == true) return
        val state = _state.value
        val apk = downloadedApk
        if (state is UpdateState.ReadyToInstall && apk != null && apk.isFile) {
            job = scope.launch { runCatchingUpdate { install(apk, state.version) } }
        } else {
            checkAndInstall()
        }
    }

    /** Hides the banner until the next periodic check. */
    fun dismiss() {
        lastCheck = SystemClock.elapsedRealtime()
        _state.value = UpdateState.Idle
    }

    fun canInstall(): Boolean = app.packageManager.canRequestPackageInstalls()

    /** Result of a PackageInstaller session, delivered by [InstallResultReceiver]. */
    internal fun onInstallResult(status: Int, message: String?) {
        val version = (_state.value as? UpdateState.Installing)?.version
            ?: (_state.value as? UpdateState.ReadyToInstall)?.version
        _state.value = when {
            status == PackageInstaller.STATUS_SUCCESS -> UpdateState.Idle
            status == PackageInstaller.STATUS_FAILURE_ABORTED && version != null ->
                UpdateState.ReadyToInstall(version)
            else -> {
                Log.w(TAG, "Install failed: status=$status $message")
                UpdateState.Failed("No se pudo instalar la actualización")
            }
        }
    }

    /** The system dialog was requested; if it never shows up, the banner offers to retry. */
    internal fun onUserActionRequested() {
        val state = _state.value
        if (state is UpdateState.Installing) _state.value = UpdateState.ReadyToInstall(state.version)
    }

    private fun checkAndInstall() {
        job = scope.launch {
            lastCheck = SystemClock.elapsedRealtime()
            // Network problems while checking are silent: the app works offline.
            val release = try {
                fetchLatestRelease()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.i(TAG, "Update check failed", e)
                null
            }
            if (release == null || release.versionCode <= installedVersionCode()) {
                if (_state.value !is UpdateState.Failed) _state.value = UpdateState.Idle
                return@launch
            }
            if (!canInstall()) {
                _state.value = UpdateState.NeedsPermission(release.versionName)
                return@launch
            }
            runCatchingUpdate {
                _state.value = UpdateState.Downloading(release.versionName)
                val apk = download(release)
                downloadedApk = apk
                install(apk, release.versionName)
            }
        }
    }

    private suspend fun runCatchingUpdate(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update failed", e)
            _state.value = UpdateState.Failed("No se pudo descargar la actualización")
        }
    }

    private fun installedVersionCode(): Long =
        PackageInfoCompat.getLongVersionCode(app.packageManager.getPackageInfo(app.packageName, 0))

    private class Release(
        val versionCode: Long,
        val versionName: String,
        val apkUrl: String,
        val sha256: String,
        val size: Long,
    )

    private fun fetchLatestRelease(): Release? {
        val conn = open(LATEST_RELEASE_API)
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (conn.responseCode != HttpsURLConnection.HTTP_OK) return null
            val body = conn.inputStream.use { it.readBytesCapped(MAX_JSON_BYTES) }.decodeToString()
            val json = JSONObject(body)
            // Tags are "v1.<versionCode>", created by the release workflow.
            val tag = json.getString("tag_name")
            val match = TAG_PATTERN.matchEntire(tag) ?: return null
            val versionCode = match.groupValues[1].toLongOrNull() ?: return null

            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name") != APK_ASSET_NAME) continue
                val url = asset.getString("browser_download_url")
                val digest = asset.optString("digest")
                val size = asset.optLong("size", -1)
                if (!url.startsWith(DOWNLOAD_URL_PREFIX)) return null
                if (!digest.startsWith("sha256:") || size !in 1..MAX_APK_BYTES) return null
                val sha256 = digest.removePrefix("sha256:").lowercase()
                if (!SHA256_PATTERN.matches(sha256)) return null
                return Release(versionCode, tag.removePrefix("v"), url, sha256, size)
            }
            return null
        } finally {
            conn.disconnect()
        }
    }

    private fun download(release: Release): File {
        val dir = File(app.cacheDir, "update").apply {
            deleteRecursively()
            mkdirs()
        }
        val file = File(dir, APK_ASSET_NAME)
        val conn = open(release.apkUrl)
        try {
            if (conn.responseCode != HttpsURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            conn.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > release.size) throw IOException("APK larger than announced")
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (total != release.size) throw IOException("APK size mismatch")
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != release.sha256) throw IOException("APK checksum mismatch")
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            conn.disconnect()
        }

        @Suppress("DEPRECATION") // the flags overload needs API 33
        val info = app.packageManager.getPackageArchiveInfo(file.path, 0)
            ?: throw IOException("Not a valid APK")
        if (info.packageName != app.packageName ||
            PackageInfoCompat.getLongVersionCode(info) != release.versionCode
        ) {
            file.delete()
            throw IOException("APK does not match the release")
        }
        return file
    }

    private fun install(apk: File, version: String) {
        _state.value = UpdateState.Installing(version)
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite(APK_ASSET_NAME, 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            // The system fills in the result extras, so the PendingIntent must be mutable.
            // It targets our own non-exported receiver explicitly.
            val callback = Intent(app, InstallResultReceiver::class.java).setPackage(app.packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(app, sessionId, callback, flags)
            session.commit(pending.intentSender)
        }
    }

    private fun open(url: String): HttpsURLConnection {
        // Casting guarantees HTTPS; redirects are only followed to other HTTPS URLs.
        val conn = URL(url).openConnection() as HttpsURLConnection
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "IronTrack-Updater")
        return conn
    }

    private fun java.io.InputStream.readBytesCapped(max: Int): ByteArray {
        val bytes = readNBytesCompat(max + 1)
        if (bytes.size > max) throw IOException("Response too large")
        return bytes
    }

    private fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (out.size() < n) {
            val read = read(buffer, 0, minOf(buffer.size, n - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        private const val TAG = "IronTrackUpdater"
        private const val REPO = "smoce/IronTrack"
        private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"
        private const val DOWNLOAD_URL_PREFIX = "https://github.com/$REPO/releases/download/"
        private const val APK_ASSET_NAME = "irontrack.apk"
        private const val MAX_APK_BYTES = 100L * 1024 * 1024
        private const val MAX_JSON_BYTES = 1024 * 1024
        private const val TIMEOUT_MS = 15_000
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
        private val TAG_PATTERN = Regex("""v1\.(\d+)""")
        private val SHA256_PATTERN = Regex("[0-9a-f]{64}")
    }
}
