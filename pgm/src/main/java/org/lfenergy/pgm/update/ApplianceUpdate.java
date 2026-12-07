package org.lfenergy.pgm.update;

import org.lfenergy.pgm.update.ApplianceUpdate.SourceUpdate;
import org.lfenergy.pgm.update.ApplianceUpdate.SymLoadGenUpdate;

/** Specified power-flow values for an existing source or symmetric load. */
public sealed interface ApplianceUpdate permits SymLoadGenUpdate, SourceUpdate {

    /** The id of the appliance in the input. */
    int id();

    /** Specified active and reactive power for a symmetric load. Generator updates are not exposed. */
    record SymLoadGenUpdate(
        int id,
        double pSpecified,
        double qSpecified
    ) implements ApplianceUpdate { }

    /** Reference voltage for a source, in per unit. */
    record SourceUpdate(
        int id,
        double uRef
    ) implements ApplianceUpdate { }
}
