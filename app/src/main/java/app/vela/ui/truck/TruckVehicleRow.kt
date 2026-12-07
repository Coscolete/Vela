package app.vela.ui.truck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.vela.R
import app.vela.ui.RouteActions
import app.vela.ui.Truck
import app.vela.ui.dpadHighlight
import app.vela.ui.icons.Sym
import app.vela.ui.icons.SymOutlined

/**
 * "Vehículo: Coche | Camión" under the mode tabs of a drive.
 *
 * Settings > Truck is the switch's home, but the vehicle belongs where the trip is planned: a
 * driver who carries a load some days should not have to leave the route to say so. Selecting
 * Camión is the same write as the Settings switch, and the plan is fetched again for it, so the
 * ETA and the line on the map change with the tap.
 */
@Composable
fun TruckVehicleRow(
    ink: Color,
    dim: Color,
    modifier: Modifier = Modifier,
) {
    val profile = Truck.profile.value
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(R.string.route_vehicle),
            style = MaterialTheme.typography.labelLarge,
            color = dim,
        )
        VehicleChip(
            label = stringResource(R.string.route_vehicle_car),
            icon = Sym.DirectionsCar,
            selected = !profile.enabled,
            ink = ink,
        ) { RouteActions.truckChanged?.invoke(false) }
        VehicleChip(
            label = stringResource(R.string.route_vehicle_truck),
            icon = SymOutlined.LocalShipping,
            selected = profile.enabled,
            ink = ink,
        ) { RouteActions.truckChanged?.invoke(true) }
        if (profile.enabled) {
            Text(
                truckSummary(profile),
                style = MaterialTheme.typography.labelLarge,
                color = dim,
            )
        }
    }
}

@Composable
private fun VehicleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    ink: Color,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.width(18.dp)) },
        shape = CircleShape,
        modifier = Modifier.dpadHighlight(CircleShape),
    )
}

/** "4,0 m · 40 t", the two numbers that decide most routes, in the reader's own decimal mark. */
private fun truckSummary(profile: app.vela.core.truck.TruckProfile): String {
    fun num(v: Double): String = if (v == kotlin.math.floor(v) && v.isFinite()) v.toLong().toString() else v.toString()
    return num(profile.heightM) + " m · " + num(profile.weightT) + " t"
}
