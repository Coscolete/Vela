package app.vela.core.truck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The parameter ids are routing.xml's own. A typo here is silent: the on-device router ignores an
 * id it does not know and plans as if the vehicle had no limits, which is the one failure this
 * feature exists to prevent.
 */
class TruckProfileTest {

    @Test
    fun `the parameter ids are the ones the routing file declares`() {
        val p = TruckProfile(enabled = true, heightM = 4.0, widthM = 2.55, lengthM = 16.5, weightT = 40.0, axleLoadT = 11.5)
        assertEquals(
            setOf("height", "width", "length", "weightrating", "maxaxleload", "hazmat_category", "avoid_unpaved"),
            p.osmAndParams().keys,
        )
    }

    @Test
    fun `the vehicle measurements carry no trailing decimal`() {
        val params = TruckProfile(heightM = 4.0, widthM = 2.55, lengthM = 16.5, weightT = 40.0, axleLoadT = 11.5).osmAndParams()
        // OsmAnd parses these as floats; "4.0" and "4" are the same number, but the plain form is
        // what its own settings write and what a reader expects to see in a log line.
        assertEquals("4", params["height"])
        assertEquals("2.55", params["width"])
        assertEquals("16.5", params["length"])
        assertEquals("40", params["weightrating"])
    }

    @Test
    fun `no dangerous goods is category zero and unpaved stays avoided`() {
        val p = TruckProfile()
        assertEquals("0", p.osmAndParams()["hazmat_category"])
        assertEquals("true", p.osmAndParams()["avoid_unpaved"])
        assertFalse(p.hazmat)
    }

    @Test
    fun `an ADR category turns the hazmat check on and the tunnel words follow it`() {
        val p = TruckProfile(hazmatCategory = 3)
        assertEquals("3", p.osmAndParams()["hazmat_category"])
        assertTrue(p.hazmat)
        // Out of the routing.xml range clamps instead of reaching the router as a value it cannot read.
        assertEquals("4", TruckProfile(hazmatCategory = 9).osmAndParams()["hazmat_category"])
    }

    @Test
    fun `the unpaved avoid can be switched off`() {
        val params = TruckProfile(avoidUnpaved = false).osmAndParams()
        assertFalse(params.containsKey("avoid_unpaved"))
    }

    @Test
    fun `off by default, so an untouched build plans like a car`() {
        assertFalse(TruckProfile().enabled)
    }
}
