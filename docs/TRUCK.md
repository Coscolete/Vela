# Truck mode

This fork of Vela plans a drive for a truck instead of a car. `SPEC.md` and `docs/book/` describe
the car routing it is built on; this file is the whole of what the fork adds.

## What it does

Settings > Truck holds the vehicle: height, width, length, weight at full load, maximum axle load,
axle count and the ADR tunnel category. It is off by default, so an untouched build plans exactly
like the upstream app.

When it is on, every DRIVE route is planned for that vehicle, planning and reroute alike. Walking,
cycling and transit are untouched.

The route panel carries the same switch as a "Vehículo: Coche | Camión" chip row, shown only while
the mode is a drive: a driver who loads some days should not have to leave the map to say so. It
writes the same preference as Settings, and the plan is fetched again for the chosen vehicle.

## Which router answers

1. The downloaded region, through the on-device OsmAnd car profile with its `profile_truck`
   branch on and the measurements as parameters, with a 3 s cap. It goes first because it is the
   only one of the two that keeps a lorry off residential streets (see below).
2. Valhalla's truck costing at `valhalla1.openstreetmap.de`, the same FOSSGIS instance as the
   car and bike routes, with a 8 s deadline. It answers when no region covers the trip or the
   region's plain search ran out of its budget, which is what a long trip over a dense region
   does. Alternates are asked for on a trip without stops.
3. The ordinary car path, only when neither truck router answered. It is logged as
   `truck: neither truck router answered, falling back to the car path`, and each route it
   returns carries `truckUnchecked`, so the route chooser says "Car route: your vehicle's height,
   weight and ADR category were not checked" instead of drawing a route the driver would trust.

Google is never asked for a truck route: its reply carries no vehicle profile, so it cannot know a
height, a weight or an ADR category. Its live traffic is therefore not available in this mode.

## Measurements and the parameter ids

Both routers read the same numbers, under their own names.

| Figure | `routing.xml` parameter | Valhalla `costing_options.truck` |
| --- | --- | --- |
| Height, m | `height` | `height` |
| Width, m | `width` | `width` |
| Length, m | `length` | `length` |
| Weight at full load, t | `weightrating` | `weight` |
| Maximum axle load, t | `maxaxleload` | `axle_load` |
| Axle count | none | `axle_count` |
| ADR tunnel category | `hazmat_category` | `hazmat` (a boolean) |
| Avoid unpaved roads | `avoid_unpaved` | `exclude_unpaved` |

The measurements are hard limits in both routers. `avoid_unpaved`, the toll, highway and ferry
chips stay soft preferences.

Valhalla is also sent `use_truck_route: 0.7`, which leans toward the signed HGV network without
making it a rule, so a last mile on an unsigned road still answers.

The ADR category is stored as 0 (none) or 1 to 4 for tunnel categories B to E, which is the order
`routing.xml` uses. `avoid_tunnels` is not needed: the category already selects the
`hazmat:a` to `hazmat:e` tunnel restrictions.

## Residential and service streets (offline)

The on-device router reads its own table, and the fork ships a copy of it with a truck-only
preference added: `core/src/main/resources/app/vela/core/truck/routing-truck.xml`. Inside the
car profile's `profile_truck` branch, before the class rules the whole table shares, it sets:

| Road class | Truck priority | The car's |
| --- | --- | --- |
| `residential` | 0.10 | 0.7 |
| `living_street` | 0.05 | 0.5 |
| `service` | 0.10 | 0.5 |
| `unclassified` | 0.40 | 0.7 |
| `tertiary` | 0.85 | 0.9 |

Priority is a multiplier on the road's cost, so 0.10 makes a residential street ten times dearer
per meter than the car finds it. A destination inside one is still reached, because entering is
unavoidable at the end, but the lorry enters as late and as briefly as the router can. The car and
the bicycle keep the table bundled with the router: this one is parsed only for a truck route, and
if the file is missing the bundled table is used (the truck then loses the preference and nothing
else).

Measured on the La Rioja region (obf rev 2026-10-02), same trips as the probe below:

| Trip | Car | Lorry |
| --- | --- | --- |
| Logrono to Haro | 47.76 km, 16 steps | 48.25 km, 18 steps |
| Haro to Alfaro | 120.33 km, 27 steps | 120.67 km, 26 steps |

The online router has no equivalent. The FOSSGIS Valhalla 3.9.3 server ignores
`low_class_penalty`, `service_penalty`, `use_living_streets`, `exclude_locations` and
`exclude_polygons` (tested with a 30 km exclusion over a route: unchanged), so a residential
preference exists only in a downloaded region.

`top_speed` was tried as the "90 km/h lorry" fix and rejected: on a 315 km trip Valhalla answered
423 km and 6 h 45 min instead of 3 h 16 min, because a lower top speed removes the motorway's
advantage. Valhalla's own truck speeds already put the lorry 19 percent above the car.

## Highway hierarchy stays off in truck mode

The baked shortcut sets are the car's and the bicycle's. A car shortcut can bridge a road the
truck may not use (a low bridge, a weight limit, `hgv=no`), and the local search at each end of a
shortcut never sees it. Truck mode therefore uses the plain search: correct first, faster later.
The cost is that a long truck route over a dense region has to fit in the router's memory budget,
where the car route would have used shortcuts.

## Where it lives

| File | Holds |
| --- | --- |
| `core/src/main/java/app/vela/core/truck/TruckProfile.kt` | The vehicle and `TruckRouting`, the process-wide value `:core` reads, the way `NoGoogle` holds its flag |
| `app/src/main/java/app/vela/ui/Truck.kt` | The `vela_settings` keys (`truck_*`), read at launch and written by the settings screen |
| `app/src/main/java/app/vela/ui/settings/sections/TruckSettings.kt` | Settings > Truck |
| `app/src/main/java/app/vela/ui/truck/TruckVehicleRow.kt` | The route panel's vehicle chips |
| `app/src/main/res/values/strings_truck.xml`, `values-es/strings_truck.xml` | Its strings, kept out of `strings.xml` so an upstream merge does not touch them |

The value is not in `calibration.json`: that file is signed with upstream's key and a truck block
there would be replaced by the next signed push.

## Not done

- No truck highway-hierarchy set is baked, so `hh-routing-shortcuts` still builds only the car
  and bicycle sets. Long offline truck routes run on the plain search.
- The offline truck route is not put through the turn-round check (`behind`, `turnRound`) that the
  car path applies on a reroute. The fallback to the car path does apply it.
- No weighbridge, rest area, height barrier or ADR place layer, and no warning on the map for a
  bridge lower than the vehicle.
- Updates are by hand. `app/src/main/java/app/vela/Fork.kt` turns the launch-time update check
  off: it reads upstream's releases, and upstream's APK cannot install over this build because the
  signing key differs. Turning it back on needs this repository's keystore secrets (so its own
  APKs install) and the check pointed at this repository's API; the tag scheme is unchanged.
- Only this fork's Spanish bake is assumed. Offline truck routing covers the regions that are
  downloaded, and the truck restrictions come from the same OpenStreetMap data as the car ones.

## How to check a change

- `./gradlew :core:testDebugUnitTest --tests '*TruckProfileTest'` pins the parameter ids, the
  plain number format and the ADR clamp.
- `ObfTruckProbeTest` routes real trips over a downloaded region:
  `--tests '*ObfTruckProbeTest*' -DvelaObf=<dir> --rerun-tasks` (a folder holding `<id>.obf`
  files and an `index.json` like ObfStore writes). Without the property it skips.
- On a phone: install with `-PappId=app.vela.truck` beside the upstream app, turn on Settings >
  Truck, set the measurements, and read `VelaDirections` in logcat. A truck answer logs no
  fallback line.

## Measurements so far

OsmAnd's builder adds the derived profile's flag to the parameter map it is handed, so that map
must be mutable: an immutable one throws `UnsupportedOperationException`, which the engine reads as
"no route found". `ObfTruckProbeTest` pins the flag.

On the La Rioja region (obf rev 2026-10-02, 5 MB) with the probe's trips:

| Trip | Car | Lorry 4.0 m / 40 t | Lorry 7.0 m / 80 t |
| --- | --- | --- | --- |
| Logrono to Haro | 47.76 km, 2631 s | 47.76 km, 2631 s | 47.76 km, 2631 s |
| Haro to Alfaro | 120.33 km, 4866 s | 120.33 km, 4865 s | 120.33 km, 4865 s |
| AP-68 tunnel carriageway (OSM `maxheight` 5.57 m) | 1.23 km, 40 s | 1.23 km, 40 s | 6.65 km, 533 s |

The main corridors carry no restriction a 4 m lorry hits, so their answers match the car's. The
tunnel trip is the proof the measurements reach the router: the 7 m lorry leaves the motorway and
adds 5.4 km, and each trip routes in under half a second.

## Not checked yet

- No trip through a weight, width, length or ADR tunnel restriction has been driven by hand.
- The fallback order (Valhalla, then the region, then the car path) has not been seen on a phone
  with the network cut mid-route.
