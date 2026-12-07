package org.lfenergy.pgm.input;

/** Definition of a voltage sensor on a node; measured values are supplied via sensor updates. */
public record SymVoltageSensor(
    int id,
    int measuredObject
) { }
