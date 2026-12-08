package org.lfenergy.pgm.update;

import org.junit.jupiter.api.Test;
import org.lfenergy.pgm.update.SensorUpdate.SymVoltageSensorUpdate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class SensorUpdateTest {

    @Test
    void rejectsAMeasuredAngleWithoutAMeasuredVoltage() {
        assertThrows(IllegalArgumentException.class, () -> new SymVoltageSensorUpdate(1, 1, null, 0.0));
    }
}
