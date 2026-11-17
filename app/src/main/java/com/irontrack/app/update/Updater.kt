package com.irontrack.app.update

import android.app.Application
import com.irontrack.app.domain.tr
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
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/** What the update banner should show. */
sealed interface UpdateState {
    data object Idle : UpdateState
    /** A newer version exists, but the user has not allowed IronTrack to install apps yet. */
    data class NeedsPermission(val version: String, val notes: String) : UpdateState
    data class Downloading(val version: String, val notes: String) : UpdateState
    /** Waiting for the system install dialog. */
    data class Installing(val version: String, val notes: String) : UpdateState
    /** Downloaded and verified, but not installed (the dialog was dismissed or could not be shown). */
    data class ReadyToInstall(val version: String, val notes: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Version and release notes of the update a state refers to, if any. */
val UpdateState.release: Pair<String, String>?
    get() = when (this) {
        is UpdateState.NeedsPermission -> version to notes
        is UpdateState.Downloading -> version to notes
        is UpdateState.Installing -> version to notes
        is UpdateState.ReadyToInstall -> version to notes
        else -> null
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
    @Volatile
    private var lastCheck = Long.MIN_VALUE / 2
    /** The verified APK and the release it belongs to, kept to retry the install. */
    @Volatile
    private var downloaded: Pair<File, ReleaseInfo>? = null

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
        val pending = downloaded
        if (state is UpdateState.ReadyToInstall && pending != null && pending.first.isFile) {
            job = scope.launch {
                runCatchingUpdate {
                    // The file waited on disk since it was checked: check it again before installing.
                    verify(pending.first, pending.second)
                    install(pending.first, state.version, state.notes)
                }
            }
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
        val release = _state.value.release
        _state.value = when {
            status == PackageInstaller.STATUS_SUCCESS -> UpdateState.Idle
            status == PackageInstaller.STATUS_FAILURE_ABORTED && release != null ->
                UpdateState.ReadyToInstall(release.first, release.second)
            else -> {
                Log.w(TAG, "Install failed: status=$status $message")
                UpdateState.Failed(tr("No se pudo instalar la actualización"))
            }
        }
    }

    /** The system dialog was requested; if it never shows up, the banner offers to retry. */
    internal fun onUserActionRequested() {
        val state = _state.value
        if (state is UpdateState.Installing) _state.value = UpdateState.ReadyToInstall(state.version, state.notes)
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
                _state.value = UpdateState.NeedsPermission(release.versionName, release.notes)
                return@launch
            }
            runCatchingUpdate {
                _state.value = UpdateState.Downloading(release.versionName, release.notes)
                val apk = download(release)
                downloaded = apk to release
                install(apk, release.versionName, release.notes)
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
            _state.value = UpdateState.Failed(tr("No se pudo descargar la actualización"))
        }
    }

    private fun installedVersionCode(): Long =
        PackageInfoCompat.getLongVersionCode(app.packageManager.getPackageInfo(app.packageName, 0))

    private fun fetchLatestRelease(): ReleaseInfo? {
        val conn = open(LATEST_RELEASE_API)
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (conn.responseCode != HttpsURLConnection.HTTP_OK) return null
            val body = conn.inputStream.use { it.readBytesCapped(MAX_JSON_BYTES) }.decodeToString()
            return ReleaseParser.parse(body, REPO)
        } finally {
            conn.disconnect()
        }
    }

    private fun download(release: ReleaseInfo): File {
        val dir = File(app.cacheDir, "update").apply {
            deleteRecursively()
            mkdirs()
        }
        val file = File(dir, ReleaseParser.APK_ASSET_NAME)
        val conn = open(release.apkUrl)
        try {
            if (conn.responseCode != HttpsURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            var total = 0L
            conn.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > release.size) throw IOException("APK larger than announced")
                        output.write(buffer, 0, read)
                    }
                }
            }
            verify(file, release)
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            conn.disconnect()
        }
        return file
    }

    /**
     * Checks a downloaded APK against its release: exact size, SHA-256, package name and
     * version code. Throws (and deletes the file) if anything differs.
     */
    private fun verify(file: File, release: ReleaseInfo) {
        try {
            if (file.length() != release.size) throw IOException("APK size mismatch")
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            if (ReleaseParser.hex(digest.digest()) != release.sha256) throw IOException("APK checksum mismatch")

            @Suppress("DEPRECATION") // the flags overload needs API 33
            val info = app.packageManager.getPackageArchiveInfo(file.path, 0)
                ?: throw IOException("Not a valid APK")
            if (info.packageName != app.packageName ||
                PackageInfoCompat.getLongVersionCode(info) != release.versionCode
            ) {
                throw IOException("APK does not match the release")
            }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

    private fun install(apk: File, version: String, notes: String) {
        _state.value = UpdateState.Installing(version, notes)
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite(ReleaseParser.APK_ASSET_NAME, 0, apk.length()).use { output ->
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
        private const val MAX_JSON_BYTES = 1024 * 1024
        private const val TIMEOUT_MS = 15_000
        private const val CHECK_INTERVAL_MS = 60L * 60 * 1000
    }
}
