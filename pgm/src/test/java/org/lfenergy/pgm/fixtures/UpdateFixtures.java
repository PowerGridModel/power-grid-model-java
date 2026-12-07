package org.lfenergy.pgm.fixtures;

import java.util.List;

import org.lfenergy.pgm.update.ApplianceUpdate;
import org.lfenergy.pgm.update.ApplianceUpdate.SourceUpdate;
import org.lfenergy.pgm.update.ApplianceUpdate.SymLoadGenUpdate;
import org.lfenergy.pgm.update.SensorUpdate;
import org.lfenergy.pgm.update.SensorUpdate.SymPowerSensorUpdate;
import org.lfenergy.pgm.update.SensorUpdate.SymVoltageSensorUpdate;
import org.lfenergy.pgm.update.Update;
import org.lfenergy.pgm.update.Updates;

public final class UpdateFixtures {

    private UpdateFixtures() { }

    public static SourceUpdate sourceUpdate(final int id, final double uRef) {

        return new SourceUpdate(id, uRef);
    }

    public static SymLoadGenUpdate loadUpdate(final int id, final double pSpecified, final double qSpecified) {

        return new SymLoadGenUpdate(id, pSpecified, qSpecified);
    }

    public static SymVoltageSensorUpdate voltageSensorUpdate(
        final int id,
        final double uSigma,
        final double uMeasured,
        final double uAngleMeasured
    ) {

        return new SymVoltageSensorUpdate(id, uSigma, uMeasured, uAngleMeasured);
    }

    public static SymVoltageSensorUpdate voltageSensorUpdate(
        final int id,
        final double uSigma,
        final double uMeasured
    ) {

        return new SymVoltageSensorUpdate(id, uSigma, uMeasured, null);
    }

    public static SymPowerSensorUpdate powerSensorUpdate(
        final int id,
        final double pMeasured,
        final double qMeasured,
        final double pSigma,
        final double qSigma
    ) {

        return new SymPowerSensorUpdate(id, pMeasured, qMeasured, pSigma, qSigma);
    }

    public static List<SensorUpdate> sensorUpdates(final SensorUpdate... sensorUpdates) {

        return List.of(sensorUpdates);
    }

    public static List<ApplianceUpdate> applianceUpdates(final ApplianceUpdate... applianceUpdates) {

        return List.of(applianceUpdates);
    }

    public static Update update(
        final List<SensorUpdate> sensorUpdates,
        final List<ApplianceUpdate> applianceUpdates
    ) {

        return new Update(sensorUpdates, applianceUpdates);
    }

    public static Updates updates(final Update... updates) {

        return new Updates(List.of(updates));
    }
}
