<!--
SPDX-FileCopyrightText: Contributors to the Power Grid Model project <powergridmodel@lfenergy.org>

SPDX-License-Identifier: MPL-2.0
-->

[![Power Grid Model logo](https://raw.githubusercontent.com/PowerGridModel/.github/main/artwork/svg/color.svg)](#)

# Power Grid Model Java

This library provides a high-level Java API for [Power Grid Model](https://github.com/PowerGridModel/power-grid-model)
using its [Java FFM bindings](https://github.com/PowerGridModel/libpower-grid-model-java).

## Power flow and state estimation

The high-level Java API supports (symmetric) calculations.

| Calculation | Java entry point | Supported solver methods |
| --- | --- | --- |
| Power flow | `PowerGridModel.calculatePowerFlow` | `NEWTON_RAPHSON` (default), `LINEAR`, `ITERATIVE_CURRENT`, `LINEAR_CURRENT` |
| State estimation | `PowerGridModel.calculateStateEstimation` | `ITERATIVE_LINEAR` (default), `NEWTON_RAPHSON` |

### Grid components

The table compares the Java input records with the
[PGM component types](https://github.com/PowerGridModel/power-grid-model/blob/v1.13.247/src/power_grid_model/_core/dataset_definitions.py)
relevant to power flow and state estimation.

| Component group | Supported Java records (PGM type) | PGM types not exposed |
| --- | --- | --- |
| Nodes | `Node` (`node`) | None |
| Branches | `Line` (`line`), two-winding `Transformer` (`transformer`) | `asym_line`, `generic_branch`, `three_winding_transformer` |
| [Links (edges)](https://github.com/PowerGridModel/power-grid-model/blob/v1.13.247/docs/user_manual/components.md#link) | None | `link` |
| Sources | `Source` (`source`) | None |
| Loads | `SymLoad` (`sym_load`) | `asym_load` |
| Generators | None | `sym_gen`, `asym_gen` |
| Shunts | None | `shunt` |
| Regulators | None | `transformer_tap_regulator`, `voltage_regulator` |
| Voltage sensors | `SymVoltageSensor` (`sym_voltage_sensor`) | `asym_voltage_sensor` |
| Power sensors | `SymPowerSensor` (`sym_power_sensor`) | `asym_power_sensor` |
| Current sensors | None | `sym_current_sensor`, `asym_current_sensor` |

`SymLoad` supports constant power, constant impedance, and constant current. Despite its name,
`LoadGenType` is used only for loads in this Java API. `Source` is a separate voltage-reference component,
not a `sym_gen` or `asym_gen` record.

`Source` and `SymLoad` are the only supported appliances. Updates can set the source reference voltage
or the load's P/Q, and both calculations return `ApplianceOutput` for these components. The Java API
does not expose generator or shunt inputs, updates, or results in either calculation. Generators and
shunts are also unavailable as [power sensor targets](#power-sensor-terminals).

### Supported inputs and results

- **Power flow:** Supply each load's active and reactive power (P/Q) and each source's reference voltage
  in the model input or in every update. No sensors are required.
- **State estimation:** PGM checks whether the measurements make each energized island observable.
  See PGM's [necessary observability condition](https://power-grid-model.readthedocs.io/en/stable/user_manual/calculations.html#necessary-observability-condition)
  for the minimum measurement requirements.
  Power sensors are not required when voltage measurements alone are sufficient. Voltage measurements
  include magnitude and optional angle; power measurements include P/Q. Measurements carry standard
  deviations, and `null` marks an unmeasured value.
- **Batches:** Both calculations accept one or more updates. The component types and IDs in the sensor
  and appliance update lists must match across the batch; their values and order can vary. Each result
  corresponds to the update at the same position in the batch.
- **Results:** Each successful update returns immutable Java records for node voltage, per-unit voltage,
  angle, and P/Q injection. PGM does not return apparent power for nodes. Each branch has one `BranchOutput`
  with P/Q, current, and PGM's apparent power (`sFrom()` and `sTo()`, in VA) at both terminals. PGM does
  not return branch power factors. Source and load records contain P/Q, current, apparent power (`s()`,
  in VA), and PGM's power factor (`pf()`). State estimation returns sensor residuals (`null` for
  unmeasured values). Power flow returns empty sensor output lists.

### Component updates

The first release focuses on batch calculations that vary load power and source reference voltage for
power flow, or sensor readings for state estimation. Each `Update` has two lists:

| `Update` accessor | Java record | PGM component | Updatable values |
| --- | --- | --- | --- |
| `applianceUpdates()` | `ApplianceUpdate.SymLoadGenUpdate` | `sym_load` | Specified active and reactive power |
| `applianceUpdates()` | `ApplianceUpdate.SourceUpdate` | `source` | Reference voltage |
| `sensorUpdates()` | `SensorUpdate.SymVoltageSensorUpdate` | `sym_voltage_sensor` | Voltage magnitude, optional angle, and standard deviation |
| `sensorUpdates()` | `SensorUpdate.SymPowerSensorUpdate` | `sym_power_sensor` | Active and reactive power and their standard deviations |

PGM supports more [component updates](https://github.com/PowerGridModel/power-grid-model/blob/v1.13.247/power_grid_model_c/power_grid_model/include/power_grid_model/auxiliary/update.hpp)
than this Java API exposes. For example, transformer tap changes are deferred: set a fixed `tapPos` in
the model input for the entire batch.

### Model and calculation settings

System frequency is set when creating the model. `new PowerGridModel(input)` uses 50 Hz;
use `new PowerGridModel(input, 60.0)` for a 60 Hz model. It is not a per-calculation setting.

`CalculationOptions` exposes the solver method, error tolerance, iteration limit, batch failure policy,
and native batch threading. By default (`0`), PGM chooses the thread count based on the available hardware
threads. Use `.withThreading(-1)` for sequential execution or `.withThreading(4)` to request four threads.
Threading controls parallelism within a batch; the `PowerGridModel` instance itself is not thread-safe.

The default options return a `SymOutput.Failure` for each failed update alongside successful results.
With `continueOnBatchError` set to `false`, any failed update causes a `BatchCalculationException`
that identifies failed updates by their zero-based batch indices.
Errors that PGM reports for the whole calculation throw an `IllegalStateException`.

### Power sensor terminals

For state estimation, `SymPowerSensor` uses `MeasuredTerminalType` to identify where P/Q is measured.
The [PGM terminal codes](https://github.com/PowerGridModel/power-grid-model/blob/v1.13.247/power_grid_model_c/power_grid_model/include/power_grid_model/common/enum.hpp#L43-L54)
include targets not exposed by the Java API:

| Power measurement target | PGM code | Java `MeasuredTerminalType` |
| --- | --- | --- |
| From terminal of a line or two-winding transformer | `0` | `BRANCH_FROM` |
| To terminal of a line or two-winding transformer | `1` | `BRANCH_TO` |
| Source | `2` | `SOURCE` |
| Load | `4` | `LOAD` |
| Shunt | `3` | Not exposed |
| Generator | `5` | Not exposed |
| Three-winding transformer terminals 1, 2, and 3 | `6`, `7`, `8` | Not exposed |

Node voltage measurements are supported through `SymVoltageSensor`.

### Not exposed in the high-level API

- Unbalanced (per-phase) power flow or state estimation, or short-circuit calculations and their voltage scaling options.
- Per-update topology, status, or tap-position changes.
- Automatic tap changing (`tap_changing_strategy`); transformer tap regulators are not exposed.
- Native calculation initialization and experimental feature settings. Java uses PGM's defaults.
- A public columnar result or selection of output fields. The core writes into native column buffers, but
  the Java API reads them into records and releases the buffers before returning.

See the [three-node example](pgm/src/test/java/org/lfenergy/pgm/PowerGridModelExampleTest.java) for both
calculations on the same grid.

## Build and test

With JDK 25, use the Gradle wrapper to build the library and run the tests:

```sh
java -jar gradle/wrapper/gradle-wrapper.jar build
```

Dependencies are resolved from Maven Central, and no private repository credentials are required.
The Maven coordinates are `org.lfenergy.powergridmodel:power.grid.model:<version>`.
For local consumption, use the wrapper with `:pgm:publishToMavenLocal`.
The [release workflow](.github/workflows/release.yml) publishes to Maven Central.

## License

This project is licensed under the Mozilla Public License, version 2.0 - see
[LICENSE](LICENSE) for details.

## Licenses third-party libraries

This project includes third-party libraries,
which are licensed under their own respective Open-Source licenses.
SPDX-License-Identifier headers are used to show which license is applicable.
The concerning license files can be found in the
[LICENSES](LICENSES) directory.

## Contributing

Please read [CODE_OF_CONDUCT](https://github.com/PowerGridModel/.github/blob/main/CODE_OF_CONDUCT.md) and [CONTRIBUTING](https://github.com/PowerGridModel/.github/blob/main/CONTRIBUTING.md) for details on the process 
for submitting pull requests to us.

## Citations

If you are using Power Grid Model in your research work, please consider citing our library using the following
references.

[![DOI](https://zenodo.org/badge/DOI/10.5281/zenodo.8054429.svg)](https://zenodo.org/record/8054429)

```bibtex
@software{Xiang_PowerGridModel_power-grid-model,
  author = {Xiang, Yu and Salemink, Peter and van Westering, Werner and Bharambe, Nitish and Govers, Martinus G.H. and van den Bogaard, Jonas and Stoeller, Bram and Wang, Zhen and Guo, Jerry Jinfeng and Figueroa Manrique, Santiago and Jagutis, Laurynas and Wang, Chenguang and van Raalte, Marc and {Contributors to the LF Energy project Power Grid Model}},
  doi = {10.5281/zenodo.8054429},
  license = {MPL-2.0},
  title = {{PowerGridModel/power-grid-model}},
  url = {https://github.com/PowerGridModel/power-grid-model}
}
@inproceedings{Xiang2023,
  author = {Xiang, Yu and Salemink, Peter and Stoeller, Bram and Bharambe, Nitish and van Westering, Werner},
  booktitle={27th International Conference on Electricity Distribution (CIRED 2023)},
  title={Power grid model: a high-performance distribution grid calculation library},
  year={2023},
  volume={2023},
  number={},
  pages={1089-1093},
  keywords={},
  doi={10.1049/icp.2023.0633}
}
```

## Contact

Please read [SUPPORT](https://github.com/PowerGridModel/.github/blob/main/SUPPORT.md) for how to connect and get into
contact with the Power Grid Model project.
