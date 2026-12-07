package org.lfenergy.pgm.update;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.applianceUpdates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.loadUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.powerSensorUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.sensorUpdates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.sourceUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.update;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.updates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.voltageSensorUpdate;

class UpdatesTest {

    @Test
    void acceptsUpdatesForTheSameComponents() {
        final Update first = update(
            sensorUpdates(voltageSensorUpdate(4, 1, 400, 0.0)),
            applianceUpdates(loadUpdate(2, 1_000, 200)));
        final Update second = update(
            sensorUpdates(voltageSensorUpdate(4, 1, 401, 0.0)),
            applianceUpdates(loadUpdate(2, 2_000, 200)));

        final Updates updates = updates(first, second);

        assertEquals(List.of(first, second), updates.updates());
    }

    @Test
    void acceptsComponentUpdatesInAnotherOrder() {
        final Update first = update(
            sensorUpdates(voltageSensorUpdate(4, 1, 400, 0.0), powerSensorUpdate(5, 1, 1, 1, 1)),
            applianceUpdates(loadUpdate(2, 1_000, 200), sourceUpdate(3, 1.0)));
        final Update reversed = update(
            sensorUpdates(powerSensorUpdate(5, 1, 1, 1, 1), voltageSensorUpdate(4, 1, 400, 0.0)),
            applianceUpdates(sourceUpdate(3, 1.0), loadUpdate(2, 2_000, 200)));

        assertEquals(2, updates(first, reversed).updates().size());
    }

    @Test
    void acceptsTheSameIdForDifferentKinds() {
        final Update first = update(
            sensorUpdates(voltageSensorUpdate(1, 1, 400, 0.0), powerSensorUpdate(1, 1, 1, 1, 1)),
            applianceUpdates(loadUpdate(1, 1_000, 200), sourceUpdate(1, 1.0)));

        assertEquals(1, updates(first).updates().size());
    }

    @Test
    void rejectsNoUpdates() {
        assertThrows(IllegalArgumentException.class, () -> updates());
    }

    @Test
    void rejectsMissingUpdateList() {
        assertThrows(NullPointerException.class, () -> new Updates(null));
    }

    @Test
    void rejectsMissingUpdateLists() {
        assertThrows(NullPointerException.class, () -> new Update(null, applianceUpdates()));
        assertThrows(NullPointerException.class, () -> new Update(sensorUpdates(), null));
    }

    @Test
    void rejectsUpdateWithFewerSensorUpdates() {
        final Update first = update(sensorUpdates(voltageSensorUpdate(4, 1, 400, 0.0)), applianceUpdates());
        final Update fewer = update(sensorUpdates(), applianceUpdates());

        assertThrows(IllegalArgumentException.class, () -> updates(first, fewer));
    }

    @Test
    void rejectsUpdateWithFewerApplianceUpdates() {
        final Update first = update(sensorUpdates(), applianceUpdates(loadUpdate(2, 1_000, 200)));
        final Update fewer = update(sensorUpdates(), applianceUpdates());

        assertThrows(IllegalArgumentException.class, () -> updates(first, fewer));
    }

    @Test
    void rejectsUpdateWithAnotherId() {
        final Update first = update(sensorUpdates(), applianceUpdates(loadUpdate(2, 1_000, 200)));
        final Update otherId = update(sensorUpdates(), applianceUpdates(loadUpdate(3, 1_000, 200)));

        assertThrows(IllegalArgumentException.class, () -> updates(first, otherId));
    }

    @Test
    void rejectsUpdateWithAnotherKindUnderTheSameId() {
        final Update first = update(
            sensorUpdates(voltageSensorUpdate(1, 1, 400, 0.0)),
            applianceUpdates(loadUpdate(1, 1_000, 200)));
        final Update otherApplianceKind = update(
            sensorUpdates(voltageSensorUpdate(1, 1, 400, 0.0)),
            applianceUpdates(sourceUpdate(1, 1.0)));
        final Update otherSensorKind = update(
            sensorUpdates(powerSensorUpdate(1, 1, 1, 1, 1)),
            applianceUpdates(loadUpdate(1, 1_000, 200)));

        assertThrows(IllegalArgumentException.class, () -> updates(first, otherApplianceKind));
        assertThrows(IllegalArgumentException.class, () -> updates(first, otherSensorKind));
    }

    @Test
    void rejectsTheSameSensorUpdateTwice() {
        final Update twice = update(
            sensorUpdates(voltageSensorUpdate(4, 1, 400, 0.0), voltageSensorUpdate(4, 1, 401, 0.0)),
            applianceUpdates());

        assertThrows(IllegalArgumentException.class, () -> updates(twice));
    }

    @Test
    void rejectsTheSameApplianceUpdateTwice() {
        final Update twice = update(
            sensorUpdates(),
            applianceUpdates(loadUpdate(2, 1_000, 200), loadUpdate(2, 2_000, 200)));

        assertThrows(IllegalArgumentException.class, () -> updates(twice));
    }
}
