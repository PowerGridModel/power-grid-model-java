package org.lfenergy.pgm;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.lfenergy.pgm.input.Input;
import org.lfenergy.pgm.input.Line;
import org.lfenergy.pgm.input.MeasuredTerminalType;
import org.lfenergy.pgm.input.Source;
import org.lfenergy.pgm.input.Transformer;
import org.lfenergy.pgm.output.ApplianceOutput;
import org.lfenergy.pgm.output.ApplianceType;
import org.lfenergy.pgm.output.BranchOutput;
import org.lfenergy.pgm.output.BranchType;
import org.lfenergy.pgm.output.Output;
import org.lfenergy.pgm.output.SymOutput;
import org.lfenergy.pgm.update.Updates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lfenergy.pgm.fixtures.InputFixtures.constantPowerLoad;
import static org.lfenergy.pgm.fixtures.InputFixtures.input;
import static org.lfenergy.pgm.fixtures.InputFixtures.line;
import static org.lfenergy.pgm.fixtures.InputFixtures.node;
import static org.lfenergy.pgm.fixtures.InputFixtures.powerSensor;
import static org.lfenergy.pgm.fixtures.InputFixtures.source;
import static org.lfenergy.pgm.fixtures.InputFixtures.transformer;
import static org.lfenergy.pgm.fixtures.InputFixtures.voltageSensor;
import static org.lfenergy.pgm.fixtures.OutputLookup.applianceOf;
import static org.lfenergy.pgm.fixtures.OutputLookup.branchOf;
import static org.lfenergy.pgm.fixtures.OutputLookup.outputOf;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.applianceUpdates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.loadUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.powerSensorUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.sensorUpdates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.sourceUpdate;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.update;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.updates;
import static org.lfenergy.pgm.fixtures.UpdateFixtures.voltageSensorUpdate;

class PowerGridModelNetworkTest {

    private static final int HV_NODE_SOURCE_SIDE = 1;
    private static final int HV_NODE_TRANSFORMER_SIDE = 2;
    private static final int LV_NODE = 3;
    private static final int LINE = 10;
    private static final int TRANSFORMER = 11;
    private static final int SOURCE = 12;
    private static final int LOAD = 13;
    private static final int LOAD_POWER_SENSOR = 14;
    private static final int LINE_POWER_SENSOR = 15;
    private static final int SOURCE_POWER_SENSOR = 16;
    private static final int HV_VOLTAGE_SENSOR = 17;
    private static final int LV_VOLTAGE_SENSOR = 18;

    private static Input feeder() {

        return input()
            .with(node(HV_NODE_SOURCE_SIDE, 10_500))
            .with(node(HV_NODE_TRANSFORMER_SIDE, 10_500))
            .with(node(LV_NODE, 400))
            .with(line(LINE, HV_NODE_SOURCE_SIDE, HV_NODE_TRANSFORMER_SIDE, 0.1, 0.1, 1e-7, 500))
            .with(transformer(TRANSFORMER, HV_NODE_TRANSFORMER_SIDE, LV_NODE, 630_000, 10_500, 400, 0.06, 6_000, 1_000, 0.01))
            .with(source(SOURCE, HV_NODE_SOURCE_SIDE, 1e10))
            .with(constantPowerLoad(LOAD, LV_NODE))
            .with(voltageSensor(HV_VOLTAGE_SENSOR, HV_NODE_SOURCE_SIDE))
            .with(voltageSensor(LV_VOLTAGE_SENSOR, LV_NODE))
            .with(powerSensor(LOAD_POWER_SENSOR, LOAD, MeasuredTerminalType.LOAD))
            .with(powerSensor(LINE_POWER_SENSOR, LINE, MeasuredTerminalType.BRANCH_FROM))
            .with(powerSensor(SOURCE_POWER_SENSOR, SOURCE, MeasuredTerminalType.SOURCE))
            .build();
    }

    @Test
    void calculatesPowerFlowOverLineAndTransformer() {
        // Given the feeder and two updates in which the load draws 100 kW and 200 kW
        final Input input = feeder();
        final double firstLoadPower = 100_000;
        final double secondLoadPower = 200_000;
        final double loadReactivePower = 10_000;
        final Updates updates = updates(
            update(
                sensorUpdates(),
                applianceUpdates(
                    sourceUpdate(SOURCE, 1.0),
                    loadUpdate(LOAD, firstLoadPower, loadReactivePower))),
            update(
                sensorUpdates(),
                applianceUpdates(
                    sourceUpdate(SOURCE, 1.0),
                    loadUpdate(LOAD, secondLoadPower, loadReactivePower))));

        // When the power flow is calculated
        final List<SymOutput> outputs;
        try (PowerGridModel model = new PowerGridModel(input)) {
            outputs = model.calculatePowerFlow(updates);
        }

        // Then every node is energized with a voltage
        assertEquals(2, outputs.size());
        for (final SymOutput symOutput : outputs) {
            final Output output = outputOf(symOutput);
            assertEquals(3, output.nodes().size());
            assertTrue(output.nodes().stream().allMatch(n -> n.energized() && n.u() > 0));
            assertApparentPower(output);
        }

        // And the load draws what was set in each update
        final Output first = outputOf(outputs.get(0));
        final Output second = outputOf(outputs.get(1));
        assertEquals(firstLoadPower, applianceOf(first, ApplianceType.SYM_LOAD).p(), 1);
        assertEquals(secondLoadPower, applianceOf(second, ApplianceType.SYM_LOAD).p(), 1);

        // And the source supplies the load plus the losses, which all pass through the line
        final BranchOutput line = branchOf(first, BranchType.LINE);
        final BranchOutput transformer = branchOf(first, BranchType.TRANSFORMER);
        final double firstSourcePower = applianceOf(first, ApplianceType.SOURCE).p();
        assertTrue(firstSourcePower > firstLoadPower, "the source also supplies the losses");
        assertEquals(firstSourcePower, line.pFrom(), 1);

        // And power leaves the branches at their to-side
        assertTrue(line.pTo() < 0);
        assertEquals(-firstLoadPower, transformer.pTo(), 1);
        assertEquals(-loadReactivePower, transformer.qTo(), 1);

        // And every branch and appliance is energized, with valid power factors for appliances
        for (final BranchOutput branch : first.branches()) {
            assertTrue(branch.energized(), branch.type() + " energized");
        }
        for (final ApplianceOutput appliance : first.appliances()) {
            assertTrue(appliance.energized(), appliance.type() + " energized");
            assertTrue(appliance.pf() >= 0 && appliance.pf() <= 1, appliance.type() + " power factor");
        }

        // And every branch and appliance has one output
        assertEquals(List.of(BranchType.LINE, BranchType.TRANSFORMER),
            first.branches().stream().map(BranchOutput::type).toList());
        assertEquals(List.of(LINE, TRANSFORMER), first.branches().stream().map(BranchOutput::id).toList());
        assertEquals(List.of(ApplianceType.SOURCE, ApplianceType.SYM_LOAD),
            first.appliances().stream().map(ApplianceOutput::type).toList());
        assertEquals(List.of(SOURCE, LOAD), first.appliances().stream().map(ApplianceOutput::id).toList());

        // And the currents match the power and voltage at their respective terminals
        final double lineVoltage = first.nodes().stream().filter(n -> n.id() == HV_NODE_SOURCE_SIDE).findFirst().orElseThrow().u();
        final double loadVoltage = first.nodes().stream().filter(n -> n.id() == LV_NODE).findFirst().orElseThrow().u();
        assertEquals(Math.hypot(line.pFrom(), line.qFrom()) / (Math.sqrt(3) * lineVoltage),
            line.iFrom(), 1e-3 * line.iFrom());
        assertEquals(Math.hypot(transformer.pTo(), transformer.qTo()) / (Math.sqrt(3) * loadVoltage),
            transformer.iTo(), 1e-3 * transformer.iTo());

        // And power flow reports no sensor residuals
        assertTrue(first.symVoltageSensors().isEmpty());
        assertTrue(first.symPowerSensors().isEmpty());
    }

    @Test
    void estimatesStateOverLineAndTransformer() {
        // Given the feeder and two updates in which every sensor measures a different power
        final Input input = feeder();
        final double firstPower = 100_000;
        final double secondPower = 200_000;
        final double reactivePower = 10_000;
        final Updates updates = updates(
            update(
                sensorUpdates(
                    voltageSensorUpdate(HV_VOLTAGE_SENSOR, 10, 10_500, 0.0),
                    voltageSensorUpdate(LV_VOLTAGE_SENSOR, 1, 400),
                    powerSensorUpdate(LOAD_POWER_SENSOR, firstPower, reactivePower, 100, 100),
                    powerSensorUpdate(LINE_POWER_SENSOR, firstPower, reactivePower, 100, 100),
                    powerSensorUpdate(SOURCE_POWER_SENSOR, firstPower, reactivePower, 100, 100)),
                applianceUpdates()),
            update(
                sensorUpdates(
                    voltageSensorUpdate(HV_VOLTAGE_SENSOR, 10, 10_500, 0.0),
                    voltageSensorUpdate(LV_VOLTAGE_SENSOR, 1, 400),
                    powerSensorUpdate(LOAD_POWER_SENSOR, secondPower, reactivePower, 100, 100),
                    powerSensorUpdate(LINE_POWER_SENSOR, secondPower, reactivePower, 100, 100),
                    powerSensorUpdate(SOURCE_POWER_SENSOR, secondPower, reactivePower, 100, 100)),
                applianceUpdates()));

        // When the state is estimated
        final List<SymOutput> outputs;
        try (PowerGridModel model = new PowerGridModel(input)) {
            outputs = model.calculateStateEstimation(updates);
        }

        // Then there is one output per update
        assertEquals(2, outputs.size());

        // And every update has estimated nodes, one output per branch, and a residual for each sensor
        for (final SymOutput symOutput : outputs) {
            final Output output = outputOf(symOutput);
            assertTrue(output.nodes().stream().allMatch(n -> Double.isFinite(n.u())));
            assertEquals(List.of(LINE, TRANSFORMER), output.branches().stream().map(BranchOutput::id).toList());
            assertApparentPower(output);
            assertEquals(2, output.symVoltageSensors().size());
            assertEquals(3, output.symPowerSensors().size());
        }

        // And the estimated load power moves with the measured power
        final double estimatedFirst = applianceOf(outputOf(outputs.get(0)), ApplianceType.SYM_LOAD).p();
        final double estimatedSecond = applianceOf(outputOf(outputs.get(1)), ApplianceType.SYM_LOAD).p();
        assertTrue(estimatedSecond > estimatedFirst);
    }

    private static void assertApparentPower(final Output output) {

        for (final BranchOutput branch : output.branches()) {
            assertEquals(Math.hypot(branch.pFrom(), branch.qFrom()), branch.sFrom(), 1e-6,
                branch.type() + " apparent power at the from terminal");
            assertEquals(Math.hypot(branch.pTo(), branch.qTo()), branch.sTo(), 1e-6,
                branch.type() + " apparent power at the to terminal");
        }
        for (final ApplianceOutput appliance : output.appliances()) {
            assertEquals(Math.hypot(appliance.p(), appliance.q()), appliance.s(), 1e-6,
                appliance.type() + " apparent power");
        }
    }

    @Test
    void acceptsExplicitCalculationOptions() {
        // Given updates with sensor values and options that name a method, tolerance and iteration limit
        final Input input = feeder();
        final Updates updates = updates(update(
            sensorUpdates(
                voltageSensorUpdate(HV_VOLTAGE_SENSOR, 10, 10_500, 0.0),
                voltageSensorUpdate(LV_VOLTAGE_SENSOR, 1, 400),
                powerSensorUpdate(LOAD_POWER_SENSOR, 100_000, 10_000, 100, 100),
                powerSensorUpdate(LINE_POWER_SENSOR, 100_000, 10_000, 100, 100),
                powerSensorUpdate(SOURCE_POWER_SENSOR, 100_000, 10_000, 100, 100)),
            applianceUpdates(
                sourceUpdate(SOURCE, 1.0),
                loadUpdate(LOAD, 100_000, 10_000))));
        final CalculationOptions linear = new CalculationOptions(CalculationMethod.LINEAR, 1e-6, 5);
        final CalculationOptions newtonRaphson = new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, 1e-6, 20);

        // When both calculations run with those options
        final List<SymOutput> powerFlow;
        final List<SymOutput> stateEstimation;
        try (PowerGridModel model = new PowerGridModel(input, 60.0)) {
            powerFlow = model.calculatePowerFlow(updates, linear);
            stateEstimation = model.calculateStateEstimation(updates, newtonRaphson);
        }

        // Then each returns one output for the one update
        assertEquals(1, powerFlow.size());
        assertEquals(1, stateEstimation.size());
    }

    @Test
    void appliesPgmDefaultsForOptionalInputValues() {
        final Input explicit = feeder();
        final Input defaults = input()
            .with(node(HV_NODE_SOURCE_SIDE, 10_500))
            .with(node(HV_NODE_TRANSFORMER_SIDE, 10_500))
            .with(node(LV_NODE, 400))
            .with(new Line(LINE, HV_NODE_SOURCE_SIDE, HV_NODE_TRANSFORMER_SIDE, 0.1, 0.1, 1e-7, 0.0, null, true, true))
            .with(new Transformer(TRANSFORMER, HV_NODE_TRANSFORMER_SIDE, LV_NODE, 2, 1, 630_000, 10_500, 400, 0.06,
                6_000, 1_000, 0.01, 5, 0, null, null, -5, 5, 250, true, true))
            .with(new Source(SOURCE, HV_NODE_SOURCE_SIDE, 1.0, null, true))
            .with(constantPowerLoad(LOAD, LV_NODE))
            .build();
        final Updates updates = updates(update(sensorUpdates(), applianceUpdates(loadUpdate(LOAD, 100_000, 10_000))));

        final Output explicitOutput;
        try (PowerGridModel model = new PowerGridModel(explicit)) {
            explicitOutput = outputOf(model.calculatePowerFlow(updates).getFirst());
        }
        final Output defaultOutput;
        try (PowerGridModel model = new PowerGridModel(defaults)) {
            defaultOutput = outputOf(model.calculatePowerFlow(updates).getFirst());
        }

        for (int i = 0; i < explicitOutput.nodes().size(); i++) {
            assertEquals(explicitOutput.nodes().get(i).u(), defaultOutput.nodes().get(i).u(), 1e-6);
        }
    }

    /** An update whose load is far beyond what the feeder can carry, so the power flow cannot converge. */
    private static Updates oneFeasibleAndOneInfeasibleUpdate() {

        return updates(
            update(sensorUpdates(), applianceUpdates(sourceUpdate(SOURCE, 1.0), loadUpdate(LOAD, 100_000, 10_000))),
            update(sensorUpdates(), applianceUpdates(sourceUpdate(SOURCE, 1.0), loadUpdate(LOAD, 1e12, 1e11))));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 2})
    void returnsAFailureForAnUpdateThatCannotBeCalculatedByDefault(final int threading) {
        // Given one update that can be calculated and one that cannot
        final Updates updates = oneFeasibleAndOneInfeasibleUpdate();

        // When the power flow runs with the default batch failure policy
        final List<SymOutput> outputs;
        try (PowerGridModel model = new PowerGridModel(feeder())) {
            outputs = model.calculatePowerFlow(updates, CalculationOptions.powerFlowDefaults().withThreading(threading));
        }

        // Then the first update succeeds and the second fails with PGM's message
        assertEquals(2, outputs.size());
        assertEquals(100_000, applianceOf(outputOf(outputs.get(0)), ApplianceType.SYM_LOAD).p(), 1);
        final SymOutput.Failure failure = assertInstanceOf(SymOutput.Failure.class, outputs.get(1));
        assertTrue(!failure.error().isBlank());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 2})
    void throwsForAnUpdateThatCannotBeCalculatedWhenStoppingOnBatchErrors(final int threading) {
        // Given one update that can be calculated and one that cannot
        final Updates updates = oneFeasibleAndOneInfeasibleUpdate();
        final CalculationOptions options = new CalculationOptions(CalculationMethod.NEWTON_RAPHSON, 1e-8, 20, false, threading);

        // When the power flow stops on batch errors
        final BatchCalculationException exception;
        try (PowerGridModel model = new PowerGridModel(feeder())) {
            exception = assertThrows(BatchCalculationException.class, () -> model.calculatePowerFlow(updates, options));

            // Then the model can still be used afterwards
            final Updates feasible = updates(update(sensorUpdates(),
                applianceUpdates(sourceUpdate(SOURCE, 1.0), loadUpdate(LOAD, 100_000, 10_000))));
            assertEquals(1, model.calculatePowerFlow(feasible).size());
        }

        // And the exception names only the failed update
        assertEquals(1, exception.failedUpdates().size());
        final BatchCalculationException.FailedUpdate failed = exception.failedUpdates().getFirst();
        assertEquals(1, failed.index());
        assertTrue(exception.getMessage().contains("#1: " + failed.error()));
    }
}
