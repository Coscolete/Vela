package app.vela.core.data

import app.vela.core.model.LatLng
import app.vela.core.model.TravelMode
import app.vela.core.truck.TruckProfile
import app.vela.core.truck.TruckRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * On-demand harness for the on-device truck profile, against a REAL region file:
 *
 *   ./gradlew :core:testDebugUnitTest --tests '*ObfTruckProbeTest' -DvelaObf=<dir> --rerun-tasks
 *
 * where <dir> holds `<id>.obf` files and an `index.json` like ObfStore writes. Every trip is
 * routed as a car and as several lorries, and every answer is printed so a route that changes can
 * be read by hand. Skipped without the property, so CI needs no files.
 */
class ObfTruckProbeTest {
    private val dir: File? = System.getProperty("velaObf")?.let { File(it) }
        ?.takeIf { File(it, "index.json").exists() }

    private data class Trip(val name: String, val from: LatLng, val to: LatLng, val restricted: Boolean = false)

    /**
     * The derived profile makes the router read the routing file's `profile_truck` branches, and
     * the builder adds that flag to the caller's map. An immutable map throws there, which surfaces
     * as "no route found" rather than as an error, so this stays pinned.
     */
    @Test
    fun theDerivedProfileFlagReachesTheRouter() {
        val params = mutableMapOf<String, String>()
        val config = net.osmand.router.RoutingConfiguration.getDefault().build(
            "truck",
            net.osmand.router.RoutingConfiguration.RoutingMemoryLimits(16, 16),
            params,
        )
        println("truck probe build: router=" + config.routerName + " params=" + params)
        assertEquals("the truck profile is the car router", "car", config.routerName)
        assertEquals("the flag the routing file branches on", "true", params["profile_truck"])
    }

    /** The fork's truck table must parse and produce the same derived profile: without it the
     *  truck silently loses its residential preference, which is invisible on the road. */
    @Test
    fun theTruckRoutingTableParses() {
        val stream = ObfRouteEngine::class.java.classLoader
            ?.getResourceAsStream("app/vela/core/truck/routing-truck.xml")
        assertTrue("app/vela/core/truck/routing-truck.xml is on the classpath", stream != null)
        val params = mutableMapOf<String, String>()
        val config = net.osmand.router.RoutingConfiguration.parseFromInputStream(stream!!).build(
            "truck", net.osmand.router.RoutingConfiguration.RoutingMemoryLimits(16, 16), params,
        )
        assertEquals("the truck profile is the car router", "car", config.routerName)
        assertEquals("the flag the routing file branches on", "true", params["profile_truck"])
    }

    @Test
    fun theLorryRoutesOverRealData() {
        assumeTrue("set -DvelaObf=<dir with obf files and index.json>", dir != null)
        val engine = ObfRouteEngine(dir!!)
        val trips = listOf(
            // Nearest towns of fixtured Spain (La Rioja): La Rioja's main corridors carry no
            // restrictions for a 4 m lorry, so these answers should match the car's.
            Trip("Logrono to Haro", LatLng(42.4627, -2.4449), LatLng(42.5763, -2.8496)),
            Trip("Logrono to Calahorra", LatLng(42.4627, -2.4449), LatLng(42.3036, -1.9646)),
            Trip("Haro to Alfaro", LatLng(42.5763, -2.8496), LatLng(42.1786, -1.7499)),
            // Across a town: the car may cut through residential streets, the lorry should not.
            Trip("Logrono across town", LatLng(42.4650, -2.4500), LatLng(42.4490, -2.4300)),
            // One carriageway of the AP-68 tunnel near Haro (OpenStreetMap maxheight 5.57 m):
            // a lorry over that height has to leave the motorway, so its route must be longer.
            Trip("AP-68 tunnel", LatLng(42.44078, -2.91854), LatLng(42.44337, -2.93266), restricted = true),
        )
        val arms = listOf(
            "car" to TruckProfile(),
            "lorry" to TruckProfile(enabled = true),
            "huge" to TruckProfile(enabled = true, heightM = 7.0, widthM = 3.5, lengthM = 25.0, weightT = 80.0, axleLoadT = 20.0),
            "ADR E" to TruckProfile(enabled = true, hazmatCategory = 4),
        )
        try {
            for (trip in trips) {
                val parts = StringBuilder(trip.name + ":")
                val km = mutableMapOf<String, Double>()
                for ((arm, profile) in arms) {
                    TruckRouting.profile = profile
                    val started = System.currentTimeMillis()
                    val route = engine.route(trip.from, trip.to, TravelMode.DRIVE, false, false, false, null).firstOrNull()
                    val taken = System.currentTimeMillis() - started
                    km[arm] = (route?.distanceMeters ?: 0.0) / 1000.0
                    parts.append(
                        " " + arm + " " + (route?.let { "%.2f km / %.0f s, %d ms, %d steps".format(it.distanceMeters / 1000, it.durationSeconds, taken, it.maneuvers.size) } ?: "NO ROUTE"),
                    )
                    assertTrue("no " + arm + " route for " + trip.name, route != null)
                }
                println("truck probe " + parts)
                if (trip.restricted) {
                    assertTrue(
                        "the oversized lorry should not fit the " + trip.name + ": car " + km["car"] + " km, huge " + km["huge"] + " km",
                        (km["huge"] ?: 0.0) > (km["car"] ?: 0.0) + 0.5,
                    )
                }
            }
        } finally {
            TruckRouting.profile = TruckProfile()
            engine.shutdown()
        }
    }
}
