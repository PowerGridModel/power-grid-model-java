package org.lfenergy.pgm.output;

import java.util.Objects;

/**
 * Power flow at both terminals of one line or transformer.
 *
 * @param type      kind of branch
 * @param id        branch ID
 * @param energized whether the branch is energized
 * @param pFrom     active power flowing into the branch at the from terminal, in W
 * @param qFrom     reactive power flowing into the branch at the from terminal, in var
 * @param iFrom     current at the from terminal, in A
 * @param pfFrom    absolute power factor at the from terminal
 * @param pTo       active power flowing into the branch at the to terminal, in W
 * @param qTo       reactive power flowing into the branch at the to terminal, in var
 * @param iTo       current at the to terminal, in A
 * @param pfTo      absolute power factor at the to terminal
 */
public record BranchOutput(
    BranchType type,
    int id,
    boolean energized,
    double pFrom,
    double qFrom,
    double iFrom,
    double pfFrom,
    double pTo,
    double qTo,
    double iTo,
    double pfTo
) {
    public BranchOutput {
        Objects.requireNonNull(type, "type");
    }
}
