package io.github.akiraaa47sketch.launcher.data

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import io.github.akiraaa47sketch.launcher.island.LiveNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.pow
import kotlin.math.roundToInt

/** The ringer: sound, vibrate or silent. */
enum class Ringer(val title: String) {
    Sound("Som"),
    Vibrate("Vibrar"),
    Silent("Silencioso"),
}

/** What the switches of the control center show. */
@Immutable
data class QuickState(
    val wifi: Boolean = false,
    /** The phone is online through mobile data. */
    val mobileData: Boolean = false,
    val bluetooth: Boolean = false,
    val airplane: Boolean = false,
    val torch: Boolean = false,
    /** The phone has a flash to light. */
    val hasTorch: Boolean = false,
    val doNotDisturb: Boolean = false,
    val ringer: Ringer = Ringer.Sound,
    val autoRotate: Boolean = false,
    val location: Boolean = false,
    /** The battery saver is on. */
    val powerSave: Boolean = false,
    /** The screen's brightness, 0..1 as the system's slider shows it. */
    val brightness: Float = 0.5f,
    val autoBrightness: Boolean = false,
    /** The launcher may change system settings (brightness, rotation): the user allows it once. */
    val canWriteSettings: Boolean = false,
)

/**
 * The switches of the control center: reads the state of the phone and changes what an
 * app may change (the flashlight, Do Not Disturb, the ringer, and with the user's leave
 * the brightness and the rotation). The rest (Wi-Fi, Bluetooth, mobile data, airplane
 * mode) only the system may change on recent Android: their panels are opened instead.
 */
class QuickSettings(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val camera = context.getSystemService(CameraManager::class.java)

    private val _state = MutableStateFlow(QuickState())
    val state: StateFlow<QuickState> = _state.asStateFlow()

    private var torchOn = false
    private val torchId: String? by lazy {
        runCatching {
            camera?.cameraIdList?.firstOrNull { id ->
                val c = camera.getCameraCharacteristics(id)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) {
                torchOn = enabled
                refresh()
            }
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    private var listening = 0

    /** Follows the phone while the control center shows (calls nest: as many [stop]s). */
    fun start() {
        if (listening++ > 0) {
            refresh()
            return
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        runCatching { ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED) }
        val resolver = context.contentResolver
        for (uri in listOf(
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
            Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
        )) runCatching { resolver.registerContentObserver(uri, false, observer) }
        runCatching { camera?.registerTorchCallback(torchCallback, handler) }
        refresh()
    }

    fun stop() {
        if (listening == 0 || --listening > 0) return
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
        runCatching { camera?.unregisterTorchCallback(torchCallback) }
    }

    /** Reads everything again. */
    fun refresh() {
        val resolver = context.contentResolver
        val wifi = runCatching { context.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == true }
            .getOrDefault(false)
        val bluetooth = runCatching {
            context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        }.getOrDefault(false)
        val airplane = Settings.Global.getInt(resolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        val mobile = runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            cm?.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }.getOrDefault(false)
        val dnd = runCatching {
            (notifications?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) >
                NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        val ringer = when (runCatching { audio?.ringerMode }.getOrNull()) {
            AudioManager.RINGER_MODE_SILENT -> Ringer.Silent
            AudioManager.RINGER_MODE_VIBRATE -> Ringer.Vibrate
            else -> Ringer.Sound
        }
        val rotate = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0) != 0
        val location = runCatching {
            val lm = context.getSystemService(LocationManager::class.java)
            if (Build.VERSION.SDK_INT >= 28) lm?.isLocationEnabled == true
            else lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true || lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        }.getOrDefault(false)
        val powerSave = runCatching { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true }.getOrDefault(false)
        val raw = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        val auto = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        _state.value = QuickState(
            wifi = wifi,
            mobileData = mobile,
            bluetooth = bluetooth,
            airplane = airplane,
            torch = torchOn,
            hasTorch = torchId != null,
            doNotDisturb = dnd,
            ringer = ringer,
            autoRotate = rotate,
            location = location,
            powerSave = powerSave,
            brightness = sliderOf(raw),
            autoBrightness = auto,
            canWriteSettings = canWriteSettings(),
        )
    }

    fun canWriteSettings(): Boolean = Settings.System.canWrite(context)

    /** Turns the flashlight on or off; false if the phone said no. */
    fun toggleTorch(): Boolean {
        val id = torchId ?: return false
        val next = !torchOn
        val ok = runCatching { camera?.setTorchMode(id, next) }.isSuccess
        if (ok) {
            torchOn = next
            refresh()
        }
        return ok
    }

    /** Whether Do Not Disturb and the silent mode may be changed here (the notification access gives it). */
    fun canChangeDnd(): Boolean =
        LiveNotifications.service != null || notifications?.isNotificationPolicyAccessGranted == true

    /** Turns Do Not Disturb on (priority only) or off; false if it may not be changed. */
    fun toggleDnd(): Boolean {
        val on = !_state.value.doNotDisturb
        val filter = if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
        val listener = LiveNotifications.service
        val ok = when {
            notifications?.isNotificationPolicyAccessGranted == true ->
                runCatching { notifications.setInterruptionFilter(filter) }.isSuccess
            listener != null -> runCatching { listener.requestInterruptionFilter(filter) }.isSuccess
            else -> false
        }
        handler.postDelayed({ refresh() }, 250)
        return ok
    }

    /** Sound → vibrate → silent → sound; false if the phone said no (silent needs the access of Do Not Disturb). */
    fun cycleRinger(): Boolean {
        val next = when (_state.value.ringer) {
            Ringer.Sound -> AudioManager.RINGER_MODE_VIBRATE
            Ringer.Vibrate -> AudioManager.RINGER_MODE_SILENT
            Ringer.Silent -> AudioManager.RINGER_MODE_NORMAL
        }
        var ok = runCatching { audio?.ringerMode = next }.isSuccess
        if (!ok && next == AudioManager.RINGER_MODE_SILENT) {
            // without that access: straight back to sound
            ok = runCatching { audio?.ringerMode = AudioManager.RINGER_MODE_NORMAL }.isSuccess
        }
        refresh()
        return ok
    }

    /** Turns the automatic rotation on or off; false without the leave to change settings. */
    fun toggleRotation(): Boolean {
        if (!canWriteSettings()) return false
        val on = !_state.value.autoRotate
        val ok = runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0)
        }.getOrDefault(false)
        refresh()
        return ok
    }

    /** Sets the brightness (0..1 of the slider); turns the automatic brightness off, as the old slider did. */
    private var lastRaw = -1

    fun setBrightness(fraction: Float): Boolean {
        if (!canWriteSettings()) return false
        val resolver = context.contentResolver
        return runCatching {
            if (_state.value.autoBrightness) {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            }
            val raw = rawOf(fraction)
            // the slider moves much finer than the setting: only real changes are written
            if (raw != lastRaw || _state.value.autoBrightness) Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, raw)
            lastRaw = raw
            _state.value = _state.value.copy(brightness = fraction.coerceIn(0f, 1f), autoBrightness = false)
        }.isSuccess
    }

    fun toggleAutoBrightness(): Boolean {
        if (!canWriteSettings()) return false
        val on = !_state.value.autoBrightness
        val ok = runCatching {
            Settings.System.putInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
        }.getOrDefault(false)
        refresh()
        return ok
    }

    /** The system's panels for what an app can't switch itself. */
    fun wifiPanel(): Intent = when {
        Build.VERSION.SDK_INT >= 29 -> Intent(Settings.Panel.ACTION_WIFI)
        else -> Intent(Settings.ACTION_WIFI_SETTINGS)
    }

    fun internetPanel(): Intent = when {
        Build.VERSION.SDK_INT >= 29 -> Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        else -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
    }

    fun bluetoothSettings(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun airplaneSettings(): Intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
    fun locationSettings(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun batterySaverSettings(): Intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
    fun castSettings(): Intent = Intent(Settings.ACTION_CAST_SETTINGS)
    fun dndAccessSettings(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    /** Where the user lets the launcher change the brightness and the rotation. */
    fun writeSettingsAccess(): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))

    /**
     * Wi-Fi can still be switched by apps before Android 10; returns false where
     * only its panel can (the caller opens it).
     */
    @Suppress("DEPRECATION")
    fun toggleWifi(): Boolean {
        if (Build.VERSION.SDK_INT >= 29) return false
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java) ?: return false
        val ok = runCatching { wifi.setWifiEnabled(!wifi.isWifiEnabled) }.getOrDefault(false)
        handler.postDelayed({ refresh() }, 400)
        return ok
    }

    companion object {
        /** The brightness setting goes from 0 to 255; the slider feels even with a gamma curve, like the system's. */
        private const val MAX = 255f
        private const val GAMMA = 2.2f

        fun sliderOf(raw: Int): Float = (raw.coerceIn(0, MAX.toInt()) / MAX).pow(1f / GAMMA)
        fun rawOf(fraction: Float): Int = (fraction.coerceIn(0f, 1f).pow(GAMMA) * MAX).roundToInt().coerceIn(1, MAX.toInt())
    }
}
