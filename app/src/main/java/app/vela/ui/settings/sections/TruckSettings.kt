package app.vela.ui.settings.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.vela.R
import app.vela.ui.dpadFieldEscape
import app.vela.ui.dpadHighlight
import app.vela.ui.settings.GroupDivider
import app.vela.ui.settings.Hint
import app.vela.ui.settings.SettingsGroup
import app.vela.ui.settings.SettingsScaffold
import app.vela.ui.settings.ToggleRow
import app.vela.ui.settings.settingsFieldColors

/**
 * Settings > Truck: the vehicle every drive is planned for.
 *
 * The measurements are hard limits in both routers, so the fields are the whole feature: the map
 * has no truck data of its own to offer. Off by default, so a build behaves exactly like the
 * upstream app until the switch is on.
 */
@Composable
internal fun TruckSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    // Reading the state here is what re-renders the screen after every write.
    val p = app.vela.ui.Truck.profile.value
    SettingsScaffold(stringResource(R.string.settings_truck), onBack) { topRow ->
        Spacer(Modifier.height(4.dp))
        SettingsGroup {
            ToggleRow(
                label = stringResource(R.string.settings_truck_on),
                checked = p.enabled,
                onCheckedChange = { app.vela.ui.Truck.set(context, p.copy(enabled = it)) },
                hint = stringResource(R.string.settings_truck_on_hint),
                // The top focusable control: Back routes its DOWN here.
                switchModifier = topRow,
            )
        }
        if (!p.enabled) {
            Hint(stringResource(R.string.settings_truck_off_hint))
        } else {
            Spacer(Modifier.height(8.dp))
            SettingsGroup(title = stringResource(R.string.settings_truck_size)) {
                MeasureRow(
                    label = R.string.settings_truck_height,
                    value = p.heightM,
                    unit = stringResource(R.string.settings_truck_unit_m),
                    range = 1.5..7.5,
                ) { app.vela.ui.Truck.set(context, p.copy(heightM = it)) }
                GroupDivider()
                MeasureRow(
                    label = R.string.settings_truck_width,
                    value = p.widthM,
                    unit = stringResource(R.string.settings_truck_unit_m),
                    range = 1.5..3.5,
                ) { app.vela.ui.Truck.set(context, p.copy(widthM = it)) }
                GroupDivider()
                MeasureRow(
                    label = R.string.settings_truck_length,
                    value = p.lengthM,
                    unit = stringResource(R.string.settings_truck_unit_m),
                    range = 5.0..25.0,
                ) { app.vela.ui.Truck.set(context, p.copy(lengthM = it)) }
                GroupDivider()
                MeasureRow(
                    label = R.string.settings_truck_weight,
                    value = p.weightT,
                    unit = stringResource(R.string.settings_truck_unit_t),
                    range = 1.5..80.0,
                ) { app.vela.ui.Truck.set(context, p.copy(weightT = it)) }
                GroupDivider()
                MeasureRow(
                    label = R.string.settings_truck_axle_load,
                    value = p.axleLoadT,
                    unit = stringResource(R.string.settings_truck_unit_t),
                    range = 1.0..20.0,
                ) { app.vela.ui.Truck.set(context, p.copy(axleLoadT = it)) }
                GroupDivider()
                AxleRow(count = p.axleCount) { app.vela.ui.Truck.set(context, p.copy(axleCount = it)) }
                Hint(stringResource(R.string.settings_truck_size_hint))
            }

            Spacer(Modifier.height(8.dp))
            SettingsGroup(title = stringResource(R.string.settings_truck_hazmat)) {
                HazmatRow(selected = p.hazmatCategory) {
                    app.vela.ui.Truck.set(context, p.copy(hazmatCategory = it))
                }
                Hint(stringResource(R.string.settings_truck_hazmat_hint))
            }

            Spacer(Modifier.height(8.dp))
            SettingsGroup {
                ToggleRow(
                    label = stringResource(R.string.settings_truck_avoid_unpaved),
                    checked = p.avoidUnpaved,
                    onCheckedChange = { app.vela.ui.Truck.set(context, p.copy(avoidUnpaved = it)) },
                    hint = stringResource(R.string.settings_truck_avoid_unpaved_hint),
                )
            }
            Spacer(Modifier.height(8.dp))
            Hint(stringResource(R.string.settings_truck_note))
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** One measurement: label on the left, a decimal field on the right. A value outside [range] is
 *  left in the box but not committed, so a half-typed number never reaches a route. */
@Composable
private fun MeasureRow(
    label: Int,
    value: Double,
    unit: String,
    range: ClosedFloatingPointRange<Double>,
    onChange: (Double) -> Unit,
) {
    var text by remember { mutableStateOf(plain(value)) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = text,
            onValueChange = { s ->
                // One separator, digits only, and short enough for a whole vehicle measurement.
                val normal = s.replace(',', '.')
                if (s.length <= 6 && normal.count { it == '.' } <= 1 && normal.all { it.isDigit() || it == '.' }) {
                    text = s
                    normal.toDoubleOrNull()?.let { if (it in range) onChange(it) }
                }
            },
            singleLine = true,
            modifier = Modifier.width(132.dp).dpadFieldEscape(),
            shape = RoundedCornerShape(16.dp),
            colors = settingsFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            suffix = { Text(unit, style = MaterialTheme.typography.bodyMedium) },
        )
    }
}

/** The axle count as chips: a stepper would need two focus stops for a number people set once. */
@Composable
private fun AxleRow(count: Int, onChange: (Int) -> Unit) {
    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.settings_truck_axles), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (2..6).forEach { n ->
                FilterChip(
                    selected = count == n,
                    onClick = { onChange(n) },
                    label = { Text(n.toString()) },
                    shape = CircleShape,
                    modifier = Modifier.dpadHighlight(CircleShape),
                )
            }
        }
    }
}

/** ADR tunnel categories: 0 is none, then B..E in routing.xml's own order, so the index IS the
 *  `hazmat_category` value the on-device profile reads. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HazmatRow(selected: Int, onChange: (Int) -> Unit) {
    val labels = listOf(
        R.string.settings_truck_hazmat_none,
        R.string.settings_truck_hazmat_b,
        R.string.settings_truck_hazmat_c,
        R.string.settings_truck_hazmat_d,
        R.string.settings_truck_hazmat_e,
    )
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEachIndexed { category, res ->
            FilterChip(
                selected = selected == category,
                onClick = { onChange(category) },
                label = { Text(stringResource(res)) },
                shape = CircleShape,
                modifier = Modifier.dpadHighlight(CircleShape),
            )
        }
    }
}

/** 4.0 prints as "4", 2.55 as "2.55". */
private fun plain(v: Double): String =
    if (v == kotlin.math.floor(v) && v.isFinite()) v.toLong().toString() else v.toString()
