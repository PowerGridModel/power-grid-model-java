package org.lfenergy.pgm.update;

import java.util.List;
import java.util.Objects;

/** The measurements and setpoints of one update. */
public record Update(List<Measurement> measurements, List<Setpoint> setpoints) {

    public Update {
        measurements = List.copyOf(Objects.requireNonNull(measurements, "measurements"));
        setpoints = List.copyOf(Objects.requireNonNull(setpoints, "setpoints"));
    }
}
