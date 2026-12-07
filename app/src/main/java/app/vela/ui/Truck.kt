package app.vela.ui

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import app.vela.core.truck.TruckProfile
import app.vela.core.truck.TruckRouting

/**
 * Settings > Truck: the vehicle every drive is planned for.
 *
 * The numbers are the driver's own, so they live in `vela_settings` and nowhere else. Calibration
 * is signed with upstream's key, and a truck block there would be replaced by the next signed
 * push. [TruckRouting] carries the same value into `:core`, which never reads an app holder.
 */
object Truck {
    val profile = mutableStateOf(TruckProfile())

    fun init(context: Context) {
        val p = read(context)
        profile.value = p
        TruckRouting.profile = p
    }

    /** One write for the whole screen: the fields commit together, so a half-typed height never
     *  reaches a route. */
    fun set(context: Context, next: TruckProfile) {
        profile.value = next
        TruckRouting.profile = next
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, next.enabled)
            .putString(KEY_HEIGHT, next.heightM.toString())
            .putString(KEY_WIDTH, next.widthM.toString())
            .putString(KEY_LENGTH, next.lengthM.toString())
            .putString(KEY_WEIGHT, next.weightT.toString())
            .putString(KEY_AXLE_LOAD, next.axleLoadT.toString())
            .putInt(KEY_AXLES, next.axleCount)
            .putInt(KEY_HAZMAT, next.hazmatCategory)
            .putBoolean(KEY_UNPAVED, next.avoidUnpaved)
            .apply()
    }

    fun setEnabled(context: Context, value: Boolean) = set(context, profile.value.copy(enabled = value))

    private fun read(c: Context): TruckProfile {
        val p = prefs(c)
        val d = TruckProfile()
        fun num(key: String, fallback: Double) = p.getString(key, null)?.toDoubleOrNull() ?: fallback
        return TruckProfile(
            enabled = p.getBoolean(KEY_ENABLED, d.enabled),
            heightM = num(KEY_HEIGHT, d.heightM),
            widthM = num(KEY_WIDTH, d.widthM),
            lengthM = num(KEY_LENGTH, d.lengthM),
            weightT = num(KEY_WEIGHT, d.weightT),
            axleLoadT = num(KEY_AXLE_LOAD, d.axleLoadT),
            axleCount = p.getInt(KEY_AXLES, d.axleCount),
            hazmatCategory = p.getInt(KEY_HAZMAT, d.hazmatCategory),
            avoidUnpaved = p.getBoolean(KEY_UNPAVED, d.avoidUnpaved),
        )
    }

    private fun prefs(c: Context) = c.getSharedPreferences("vela_settings", Context.MODE_PRIVATE)

    private const val KEY_ENABLED = "truck_enabled"
    private const val KEY_HEIGHT = "truck_height"
    private const val KEY_WIDTH = "truck_width"
    private const val KEY_LENGTH = "truck_length"
    private const val KEY_WEIGHT = "truck_weight"
    private const val KEY_AXLE_LOAD = "truck_axle_load"
    private const val KEY_AXLES = "truck_axles"
    private const val KEY_HAZMAT = "truck_hazmat"
    private const val KEY_UNPAVED = "truck_avoid_unpaved"
}
