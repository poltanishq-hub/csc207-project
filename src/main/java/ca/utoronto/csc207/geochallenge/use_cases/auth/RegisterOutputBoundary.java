package ca.utoronto.csc207.geochallenge.use_cases.auth;

import java.util.List;

/** Presenter boundary for registration outcomes. */
public interface RegisterOutputBoundary extends AuthenticationOutputBoundary {
    void prepareValidationFailure(List<AuthenticationFailure> failures);
}
