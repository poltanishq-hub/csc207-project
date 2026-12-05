package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Application boundary for ending the current local player session. */
public interface LogoutInputBoundary {
  /** Signs the current player out. */
  void execute();
}
