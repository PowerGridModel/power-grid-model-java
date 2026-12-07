package org.lfenergy.pgm.update;

import org.jspecify.annotations.Nullable;
import org.lfenergy.pgm.update.SensorUpdate.SymPowerSensorUpdate;
import org.lfenergy.pgm.update.SensorUpdate.SymVoltageSensorUpdate;

/**
 * A sensor's measured values and their uncertainty for one update. A {@code null} measured value means
 * the sensor did not measure it in this update.
 */
public sealed interface SensorUpdate permits SymVoltageSensorUpdate, SymPowerSensorUpdate {

    /** The id of the sensor in the input. */
    int id();

    /**
     * Update to a symmetric voltage sensor's readings.
     *
     * @param uSigma         standard deviation of the voltage measurement in volts
     * @param uMeasured      voltage in volts; {@code null} when not measured
     * @param uAngleMeasured voltage angle in radians; {@code null} when the sensor measures magnitude only
     */
    record SymVoltageSensorUpdate(
        int id,
        double uSigma,
        @Nullable Double uMeasured,
        @Nullable Double uAngleMeasured
    ) implements SensorUpdate {

        public SymVoltageSensorUpdate {
            if (uMeasured == null && uAngleMeasured != null) {
                throw new IllegalArgumentException(
                    "Voltage sensor %d has a measured angle without a measured voltage".formatted(id));
            }
        }
    }

    /**
     * Update to a symmetric power sensor's readings.
     *
     * @param pMeasured active power in watts; {@code null} when not measured
     * @param qMeasured reactive power in vars; {@code null} when not measured
     * @param pSigma    standard deviation of the active power measurement in watts
     * @param qSigma    standard deviation of the reactive power measurement in vars
     */
    record SymPowerSensorUpdate(
        int id,
        @Nullable Double pMeasured,
        @Nullable Double qMeasured,
        double pSigma,
        double qSigma
    ) implements SensorUpdate { }
}
