package org.lfenergy.pgm.input;

/** Definition of a power sensor on a branch or appliance terminal; measured values are supplied via sensor updates. */
public record SymPowerSensor(
    int id,
    int measuredObject,
    MeasuredTerminalType measuredTerminalType
) { }
