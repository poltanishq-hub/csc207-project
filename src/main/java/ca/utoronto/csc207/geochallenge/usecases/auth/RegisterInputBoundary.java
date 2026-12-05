package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Application boundary for account registration. */
public interface RegisterInputBoundary {
  /** Submits the player's account details for registration. */
  void execute(RegisterInputData inputData);
}
