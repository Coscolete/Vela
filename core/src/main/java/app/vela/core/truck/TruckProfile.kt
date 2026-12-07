package app.vela.core.truck

/**
 * The vehicle a drive is planned for (Settings > Truck). Both routers take the same numbers: the
 * on-device OsmAnd profile reads them as routing.xml parameters, Valhalla as
 * `costing_options.truck`.
 *
 * Held process-wide the way [app.vela.core.data.RoutingPrefs] holds the avoid switches: a fact
 * about the user, not about one request. `:app` owns the preference file and pushes the profile
 * into [TruckRouting].
 */
data class TruckProfile(
    val enabled: Boolean = false,
    /** Meters, over the whole vehicle. */
    val heightM: Double = 4.0,
    val widthM: Double = 2.55,
    val lengthM: Double = 16.5,
    /** Metric tons, the vehicle's permitted maximum at full load. */
    val weightT: Double = 40.0,
    /** Metric tons on one axle. */
    val axleLoadT: Double = 11.5,
    val axleCount: Int = 5,
    /** 0 = no dangerous goods, 1..4 = ADR tunnel restriction category B..E. */
    val hazmatCategory: Int = 0,
    /** Keep off tracks and unpaved roads, as a loaded truck should. */
    val avoidUnpaved: Boolean = true,
) {
    val hazmat: Boolean get() = hazmatCategory > 0

    /** routing.xml parameter ids, read by the car profile's `profile_truck` branch. */
    fun osmAndParams(): Map<String, String> = buildMap {
        put("height", fmt(heightM))
        put("width", fmt(widthM))
        put("length", fmt(lengthM))
        // weightrating is the permitted maximum at full load; weight is the generic maxweight test.
        put("weightrating", fmt(weightT))
        put("maxaxleload", fmt(axleLoadT))
        put("hazmat_category", hazmatCategory.coerceIn(0, 4).toString())
        if (avoidUnpaved) put("avoid_unpaved", "true")
    }

    private fun fmt(v: Double): String =
        if (v == kotlin.math.floor(v) && v.isFinite()) v.toLong().toString() else v.toString()
}

/**
 * The profile the engines read. `:app` writes it from the settings screen; `:core` never reads
 * an app holder, so the value is pushed down here the way [app.vela.core.data.NoGoogle] is.
 */
object TruckRouting {
    @Volatile var profile: TruckProfile = TruckProfile()
}
