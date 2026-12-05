package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.List;

/** Presenter boundary for registration outcomes. */
public interface RegisterOutputBoundary extends AuthenticationOutputBoundary {
  /**
   * Reports the individual fields that failed registration validation.
   *
   * @param failures validation failures to present together
   */
  void prepareValidationFailure(List<AuthenticationFailure> failures);
}
