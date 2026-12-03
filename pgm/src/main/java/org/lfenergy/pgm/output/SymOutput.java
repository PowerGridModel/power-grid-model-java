package org.lfenergy.pgm.output;

import java.util.Objects;

/**
 * Outcome of one update. An update either succeeds with an {@link Output} or, when the calculation
 * continues on batch errors, fails with PGM's error message.
 */
public sealed interface SymOutput permits SymOutput.Success, SymOutput.Failure {

    /** An update that was calculated. */
    record Success(Output output) implements SymOutput {
        public Success {
            Objects.requireNonNull(output, "output");
        }
    }

    /** An update that PGM could not calculate, for example because the solver did not converge. */
    record Failure(String error) implements SymOutput {
        public Failure {
            Objects.requireNonNull(error, "error");
        }
    }
}
