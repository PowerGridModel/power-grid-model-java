package org.lfenergy.pgm.output;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutputTest {

    @Test
    void createsAnOutputFromNodesOnly() {
        final NodeOutput node = new NodeOutput(1, true, 400, 1.0, 0.0, 0, 0);

        final Output output = new Output(List.of(node));

        assertEquals(List.of(node), output.nodes());
        assertTrue(output.branches().isEmpty());
        assertTrue(output.appliances().isEmpty());
        assertTrue(output.symVoltageSensors().isEmpty());
        assertTrue(output.symPowerSensors().isEmpty());
    }

    @Test
    void rejectsMissingOutcome() {
        assertThrows(NullPointerException.class, () -> new SymOutput.Success(null));
        assertThrows(NullPointerException.class, () -> new SymOutput.Failure(null));
    }

    @Test
    void retainsSuppliedApparentPowerWithoutRecalculatingIt() {
        final double apparentPower = Math.nextUp(5.0);
        final ApplianceOutput output = new ApplianceOutput(ApplianceType.SYM_LOAD, 1, true, 3, 4, 1, apparentPower, 0.6);

        assertEquals(apparentPower, output.s());
        assertEquals(0.6, output.pf());
    }

    @Test
    void retainsSuppliedApparentPowerAtBothBranchTerminals() {
        final double sFrom = Math.nextUp(5.0);
        final double sTo = Math.nextUp(13.0);
        final BranchOutput output = new BranchOutput(BranchType.LINE, 1, true,
            3, 4, 1, sFrom, 0.6, -5, -12, 2, sTo, 5.0 / 13.0);

        assertEquals(sFrom, output.sFrom());
        assertEquals(sTo, output.sTo());
    }

    @Test
    void rejectsMissingComponentType() {
        assertThrows(NullPointerException.class, () -> new BranchOutput(null, 1, true, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        assertThrows(NullPointerException.class, () -> new ApplianceOutput(null, 1, true, 0, 0, 0, 0, 0));
    }
}
