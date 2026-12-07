package org.lfenergy.pgm.update;

import java.util.List;
import java.util.Objects;

/** Sensor and appliance updates for one calculation scenario. */
public record Update(List<SensorUpdate> sensorUpdates, List<ApplianceUpdate> applianceUpdates) {

    public Update {
        sensorUpdates = List.copyOf(Objects.requireNonNull(sensorUpdates, "sensorUpdates"));
        applianceUpdates = List.copyOf(Objects.requireNonNull(applianceUpdates, "applianceUpdates"));
    }
}
