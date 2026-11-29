package com.example.workout.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.example.workout.WorkoutApp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * In-app updates from the public GitHub repo's Releases. The app only touches the network when the
 * user taps "Check for updates". Installing goes through [PackageInstaller]; Android shows its own
 * confirmation, and the update keeps all data because every release is signed with the same key.
 */
class Updater(private val context: Context) {
  sealed interface State {
    data object Idle : State
    data object Checking : State
    data object UpToDate : State
    data class Available(val version: String, val bytes: Long) : State
    data class Downloading(val version: String, val percent: Int) : State
    data object Installing : State
    data class Failed(val message: String) : State
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var job: Job? = null
  private var latest: Asset? = null
  private var available: State.Available? = null // the newer release found by the last check, kept for retries

  private val _state = MutableStateFlow<State>(State.Idle)
  val state: StateFlow<State> = _state.asStateFlow()

  /** versionName of the installed app; "dev" for local builds (which can't update themselves). */
  val currentVersion: String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "dev"

  val canUpdate get() = currentVersion != "dev"

  /** One button drives the whole flow: check → (if newer) download and install; after a failure, retry. */
  fun onAction() {
    if (job?.isActive == true || !canUpdate) return
    job = scope.launch {
      val found = available
      val apk = latest
      if (found != null && apk != null && _state.value.let { it is State.Available || it is State.Failed }) {
        downloadAndInstall(found.version, apk)
      } else {
        check()
      }
    }
  }

  private suspend fun check() {
    available = null
    _state.value = State.Checking
    _state.value = try {
      val release = withContext(Dispatchers.IO) { fetchLatest() }
      val apk = release.assets.firstOrNull { it.name.endsWith(".apk") }
      val version = release.tagName.removePrefix("v")
      if (apk == null || !isNewer(version, currentVersion)) {
        State.UpToDate
      } else {
        latest = apk
        State.Available(version, apk.size).also { available = it }
      }
    } catch (e: Exception) {
      State.Failed("Couldn't reach GitHub. Check your connection and try again.")
    }
  }

  private suspend fun downloadAndInstall(version: String, apk: Asset) {
    _state.value = State.Downloading(version, 0)
    try {
      val file = withContext(Dispatchers.IO) {
        download(apk) { _state.value = State.Downloading(version, it) }
      }
      _state.value = State.Installing
      withContext(Dispatchers.IO) { install(file) }
      // The installer reports back through InstallReceiver; on success Android restarts the app.
    } catch (e: Exception) {
      _state.value = State.Failed("Download failed. Tap to try again.")
    }
  }

  internal fun onInstallResult(status: Int, message: String?) {
    _state.value = when (status) {
      PackageInstaller.STATUS_SUCCESS -> State.Idle
      // Cancelled, or Android first sent the user to allow Lift Log as an install source: one tap retries.
      PackageInstaller.STATUS_FAILURE_ABORTED -> available ?: State.Idle
      PackageInstaller.STATUS_FAILURE_CONFLICT -> State.Failed("Update rejected: this release is signed with a different key than the installed app.")
      else -> State.Failed("Install failed${message?.let { ": $it" } ?: "."}")
    }
  }

  private fun fetchLatest(): Release {
    val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
    conn.connectTimeout = 15_000
    conn.readTimeout = 15_000
    conn.setRequestProperty("Accept", "application/vnd.github+json")
    conn.setRequestProperty("User-Agent", "LiftLog-Android")
    try {
      if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
      return json.decodeFromString(Release.serializer(), conn.inputStream.bufferedReader().use { it.readText() })
    } finally {
      conn.disconnect()
    }
  }

  private fun download(apk: Asset, onProgress: (Int) -> Unit): File {
    val dir = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
    val file = File(dir, "update.apk")
    val conn = URL(apk.url).openConnection() as HttpURLConnection // follows GitHub's redirect to its CDN
    conn.connectTimeout = 15_000
    conn.readTimeout = 30_000
    conn.setRequestProperty("User-Agent", "LiftLog-Android")
    try {
      if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
      val total = apk.size.takeIf { it > 0 } ?: conn.contentLengthLong
      conn.inputStream.use { input ->
        file.outputStream().use { out ->
          val buf = ByteArray(64 * 1024)
          var done = 0L
          var lastPercent = -1
          while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            done += n
            val percent = if (total > 0) (done * 100 / total).toInt() else 0
            if (percent != lastPercent) {
              lastPercent = percent
              onProgress(percent)
            }
          }
          if (total > 0 && done != total) error("Incomplete download")
        }
      }
    } finally {
      conn.disconnect()
    }
    return file
  }

  private fun install(file: File) {
    val installer = context.packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
      setAppPackageName(context.packageName)
      // Lets Android skip the confirmation once Lift Log has installed itself before (Android 12+).
      if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    val sessionId = installer.createSession(params)
    installer.openSession(sessionId).use { session ->
      session.openWrite("liftlog.apk", 0, file.length()).use { out ->
        file.inputStream().use { it.copyTo(out) }
        session.fsync(out)
      }
      val callback = PendingIntent.getBroadcast(
        context,
        sessionId,
        Intent(context, InstallReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE, // the installer fills in the status extras
      )
      session.commit(callback.intentSender)
    }
  }

  @Serializable
  private data class Release(@SerialName("tag_name") val tagName: String, val assets: List<Asset> = emptyList())

  @Serializable
  internal data class Asset(val name: String, val size: Long = 0, @SerialName("browser_download_url") val url: String)

  companion object {
    private const val LATEST_URL = "https://api.github.com/repos/dario-wat/lift-log/releases/latest"
    private val json = Json { ignoreUnknownKeys = true }

    /** True when [candidate] (e.g. "1.10") is a higher dotted version than [installed] (e.g. "1.9"). */
    fun isNewer(candidate: String, installed: String): Boolean {
      fun parts(v: String) = v.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
      val a = parts(candidate)
      val b = parts(installed)
      for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
      }
      return false
    }
  }
}

/** Receives PackageInstaller's result: shows Android's confirmation screen, or reports the outcome. */
class InstallReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      @Suppress("DEPRECATION")
      val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
      context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      return
    }
    (context.applicationContext as WorkoutApp).updater
      .onInstallResult(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
  }
}
