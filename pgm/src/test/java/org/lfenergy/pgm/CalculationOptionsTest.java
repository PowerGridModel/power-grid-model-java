package org.lfenergy.pgm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculationOptionsTest {

    @Test
    void keepsTheValuesItIsGiven() {
        final CalculationMethod method = CalculationMethod.NEWTON_RAPHSON;
        final double errorTolerance = 1e-6;
        final int maxIterations = 15;

        final CalculationOptions options = new CalculationOptions(method, errorTolerance, maxIterations);

        assertEquals(method, options.method());
        assertEquals(errorTolerance, options.errorTolerance());
        assertEquals(maxIterations, options.maxIterations());
        assertFalse(options.continueOnBatchError());
        assertEquals(0, options.threading());
    }

    @Test
    void keepsTheChoiceToContinueOnBatchErrors() {
        final CalculationOptions options = new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, 1e-6, 15, true);

        assertTrue(options.continueOnBatchError());
        assertEquals(0, options.threading());
    }

    @Test
    void continuesOnBatchErrorsWithTheDefaults() {
        assertTrue(CalculationOptions.powerFlowDefaults().continueOnBatchError());
        assertTrue(CalculationOptions.stateEstimationDefaults().continueOnBatchError());
    }

    @Test
    void defaultsToAutomaticThreadingAndNewtonRaphsonForPowerFlow() {
        final CalculationOptions options = CalculationOptions.powerFlowDefaults();

        assertEquals(CalculationMethod.NEWTON_RAPHSON, options.method());
        assertEquals(0, options.threading());
    }

    @Test
    void defaultsToAutomaticThreadingAndIterativeLinearForStateEstimation() {
        final CalculationOptions options = CalculationOptions.stateEstimationDefaults();

        assertEquals(CalculationMethod.ITERATIVE_LINEAR, options.method());
        assertEquals(0, options.threading());
    }

    @Test
    void canChooseBatchThreadingWithoutChangingOtherOptions() {
        final CalculationOptions options = new CalculationOptions(CalculationMethod.LINEAR, 1e-6, 15, false);

        assertEquals(new CalculationOptions(CalculationMethod.LINEAR, 1e-6, 15, false, 2), options.withThreading(2));
        assertEquals(-1, options.withThreading(-1).threading());
        assertEquals(0, options.threading());
    }

    @Test
    void rejectsThreadingBelowMinusOne() {
        assertThrows(IllegalArgumentException.class, () -> CalculationOptions.powerFlowDefaults().withThreading(-2));
    }

    @Test
    void rejectsToleranceThatIsNotPositiveAndFinite() {
        assertThrows(IllegalArgumentException.class, () -> new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, -1e-8, 20));
        assertThrows(IllegalArgumentException.class,
            () -> new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, Double.NaN, 20));
    }

    @Test
    void rejectsIterationLimitThatIsNotPositive() {
        assertThrows(IllegalArgumentException.class, () -> new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, 1e-8, 0));
    }
}
