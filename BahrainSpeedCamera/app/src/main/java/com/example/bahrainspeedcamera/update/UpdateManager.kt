package com.example.bahrainspeedcamera.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import com.example.bahrainspeedcamera.App
import com.example.bahrainspeedcamera.BuildConfig
import com.example.bahrainspeedcamera.MainActivity
import com.example.bahrainspeedcamera.Notifications
import com.example.bahrainspeedcamera.data.SettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Finds, downloads, verifies and installs new versions from the app's GitHub releases. */
class UpdateManager(private val app: App, private val settings: SettingsManager) {
    private val scope = MainScope()
    private val lock = Mutex()
    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val dir = File(app.cacheDir, "updates")
    private var lastCheckAt = 0L

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Unknown)
    val state: StateFlow<UpdateState> = _state

    /** Android's per-app "install unknown apps" switch. */
    val canInstall: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || app.packageManager.canRequestPackageInstalls()

    /** Android 12 and later let an app update itself without a prompt once it's allowed to install. */
    val canInstallSilently: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && canInstall

    private val onMeteredNetwork: Boolean
        get() = (app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered

    fun checkNow() = scope.launch { refresh() }

    /** Looks for a new version and, with automatic updates on, downloads it over Wi-Fi. */
    suspend fun refresh() = lock.withLock {
        val before = _state.value
        if (before is UpdateState.Installing) return@withLock
        lastCheckAt = SystemClock.elapsedRealtime()
        _state.value = UpdateState.Checking
        val release = try {
            fetchLatest()
        } catch (e: CancellationException) {
            _state.value = before
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed", e)
            _state.value = when {
                before.pending != null -> before
                else -> UpdateState.Failed("Couldn't check for updates. Check your internet connection and try again.", null)
            }
            return@withLock
        }
        when {
            release == null || !Release.isNewer(release.version, BuildConfig.VERSION_NAME) -> {
                dir.deleteRecursively()
                _state.value = UpdateState.UpToDate
            }
            apkFile(release).exists() -> _state.value = UpdateState.Ready(release)
            else -> {
                _state.value = UpdateState.Available(release)
                if (settings.settings.value.autoUpdate && !onMeteredNetwork) download(release)
            }
        }
    }

    /** The Update button: downloads if needed, then installs. */
    fun updateNow() = scope.launch {
        lock.withLock {
            val release = _state.value.pending ?: return@withLock
            if (_state.value is UpdateState.Installing) return@withLock
            if (!apkFile(release).exists() && !download(release)) return@withLock
            _state.value = UpdateState.Ready(release)
            if (canInstall) install(release) else askForInstallPermission(release)
        }
    }

    /** Android can restart the app when the switch is flipped, so the request is remembered on disk. */
    private fun askForInstallPermission(release: Release?) {
        prefs.edit { putString(KEY_INSTALL_AFTER_PERMISSION, release?.version) }
        app.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openInstallPermission() = askForInstallPermission(null)

    /** Called whenever the app comes on screen. */
    fun onAppOpened() = scope.launch {
        val now = SystemClock.elapsedRealtime()
        val stale = lastCheckAt == 0L || now - lastCheckAt > 15 * 60 * 1000 || prefs.contains(KEY_INSTALL_AFTER_PERMISSION)
        if (_state.value !is UpdateState.Ready && stale) refresh()
        val ready = _state.value as? UpdateState.Ready ?: return@launch
        if (prefs.getString(KEY_INSTALL_AFTER_PERMISSION, null) == ready.release.version) {
            prefs.edit { remove(KEY_INSTALL_AFTER_PERMISSION) }
            if (canInstall) lock.withLock { install(ready.release) }
        }
    }

    /** Runs a few times a day, whether or not the app is open. */
    suspend fun runInBackground(): Boolean {
        refresh()
        when (val s = _state.value) {
            is UpdateState.Failed -> return false
            is UpdateState.Available -> notifyOnce("available", s.release, "Version ${s.release.version} is available", "Tap to update")
            is UpdateState.Ready ->
                if (settings.settings.value.autoUpdate && canInstallSilently && app.isIdle) {
                    lock.withLock { install(s.release) }
                } else if (!app.isOnScreen) {
                    notifyOnce("ready", s.release, "Version ${s.release.version} is ready", "Tap to install it")
                }
            else -> Unit
        }
        return true
    }

    fun onInstallNeedsConfirmation(confirm: Intent) {
        val release = _state.value.pending
        if (release != null) _state.value = UpdateState.Ready(release)
        if (app.isOnScreen) app.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        else if (release != null) notifyOnce("ready", release, "Version ${release.version} is ready", "Tap to install it")
    }

    fun onInstallFailed(status: Int, detail: String?) {
        Log.w(TAG, "Install failed: $status $detail")
        val release = _state.value.pending
        _state.value = when {
            // The person pressed Cancel, so the update stays ready for later.
            status == PackageInstaller.STATUS_FAILURE_ABORTED && release != null -> UpdateState.Ready(release)
            status == PackageInstaller.STATUS_FAILURE_STORAGE ->
                UpdateState.Failed("Not enough free storage to install the update.", release)
            status == PackageInstaller.STATUS_FAILURE_CONFLICT ->
                UpdateState.Failed("This copy was signed differently. Uninstall it, then install the new version from GitHub.", release)
            else -> UpdateState.Failed("Android couldn't install the update. Try again.", release)
        }
    }

    private fun notifyOnce(stage: String, release: Release, title: String, text: String) {
        val key = "$stage ${release.version}"
        if (prefs.getString(KEY_NOTIFIED, null) == key) return
        prefs.edit { putString(KEY_NOTIFIED, key) }
        Notifications.showUpdate(app, title, text, MainActivity.pendingIntent(app, showUpdate = true))
    }

    private fun apkFile(release: Release) = File(dir, "${release.version.filter { it.isLetterOrDigit() || it == '.' }}.apk")

    private suspend fun fetchLatest(): Release? = withContext(Dispatchers.IO) {
        val conn = open(LATEST_URL, "application/vnd.github+json")
        try {
            when (val code = conn.responseCode) {
                200 -> Release.parse(conn.inputStream.bufferedReader().use { it.readText() })
                404 -> null
                // GitHub limits checks per internet address, and mobile networks share one between many phones.
                403, 429 -> latestFromWebsite()
                else -> throw IOException("GitHub answered $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** The website's "latest" link redirects to the newest release's page, whose address ends in the version. */
    private fun latestFromWebsite(): Release? {
        val conn = open("$REPO_URL/releases/latest", "text/html").apply { instanceFollowRedirects = false }
        try {
            conn.responseCode
            return Release.fromPageAddress(conn.getHeaderField("Location") ?: throw IOException("GitHub gave no release address"), REPO_URL)
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String, accept: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        setRequestProperty("Accept", accept)
        setRequestProperty("User-Agent", "BahrainSpeedCamera/${BuildConfig.VERSION_NAME}")
        connectTimeout = 15000
        readTimeout = 30000
    }

    /** The file only gets its final name once its size, checksum and package have been checked. */
    private suspend fun download(release: Release): Boolean {
        _state.value = UpdateState.Downloading(release, 0)
        return try {
            withContext(Dispatchers.IO) {
                dir.deleteRecursively()
                dir.mkdirs()
                val part = File(dir, "download.part")
                val digest = MessageDigest.getInstance("SHA-256")
                val conn = open(release.apkUrl, "application/octet-stream")
                try {
                    if (conn.responseCode != 200) throw IOException("Download answered ${conn.responseCode}")
                    val total = if (release.sizeBytes > 0) release.sizeBytes else conn.contentLength.toLong()
                    var done = 0L
                    conn.inputStream.use { input ->
                        part.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                digest.update(buffer, 0, n)
                                done += n
                                if (total > 0) _state.value = UpdateState.Downloading(release, (done * 100 / total).toInt().coerceAtMost(100))
                            }
                        }
                    }
                    if (release.sizeBytes > 0 && done != release.sizeBytes) throw IOException("Got $done of ${release.sizeBytes} bytes")
                } finally {
                    conn.disconnect()
                }
                val hash = digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
                if (release.sha256 != null && hash != release.sha256) throw IOException("Checksum doesn't match")
                val info = app.packageManager.getPackageArchiveInfo(part.path, 0) ?: throw IOException("Not an app file")
                if (info.packageName != app.packageName || PackageInfoCompat.getLongVersionCode(info) <= BuildConfig.VERSION_CODE) {
                    throw IOException("Not a newer version of this app")
                }
                if (!part.renameTo(apkFile(release))) throw IOException("Couldn't save the update")
            }
            _state.value = UpdateState.Ready(release)
            true
        } catch (e: CancellationException) {
            _state.value = UpdateState.Available(release)
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update download failed", e)
            _state.value = UpdateState.Failed("The download didn't finish. Try again.", release)
            false
        }
    }

    private suspend fun install(release: Release) {
        _state.value = UpdateState.Installing(release)
        try {
            withContext(Dispatchers.IO) {
                val file = apkFile(release)
                val installer = app.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(app.packageName)
                    setSize(file.length())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) setInstallReason(PackageManager.INSTALL_REASON_USER)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                    }
                }
                val id = installer.createSession(params)
                installer.openSession(id).use { session ->
                    session.openWrite("base.apk", 0, file.length()).use { out ->
                        file.inputStream().use { it.copyTo(out) }
                        session.fsync(out)
                    }
                    // Android fills in the result, so the intent has to be mutable.
                    val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                    val result = PendingIntent.getBroadcast(
                        app, id, Intent(app, InstallResultReceiver::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or mutable,
                    )
                    session.commit(result.intentSender)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't start the install", e)
            _state.value = UpdateState.Failed("Android couldn't install the update. Try again.", release)
        }
    }

    /** First run of a new version. */
    fun onUpdated() {
        dir.deleteRecursively()
        prefs.edit { clear() }
        Notifications.showUpdate(
            app, "Updated to version ${BuildConfig.VERSION_NAME}", "Tap to open Bahrain Speed Camera",
            MainActivity.pendingIntent(app),
        )
    }

    companion object {
        private const val TAG = "SpeedCameraUpdate"
        private const val KEY_INSTALL_AFTER_PERMISSION = "install_after_permission"
        private const val KEY_NOTIFIED = "notified"
        const val REPO_URL = "https://github.com/NB6RULES/Bahrain-Speed-Camera"
        private const val LATEST_URL = "https://api.github.com/repos/NB6RULES/Bahrain-Speed-Camera/releases/latest"
    }
}
