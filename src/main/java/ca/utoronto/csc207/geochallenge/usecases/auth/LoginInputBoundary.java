package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Application boundary for account login. */
public interface LoginInputBoundary {
  /**
   * Authenticates the submitted login credentials.
   *
   * @param inputData submitted email and password
   */
  void execute(LoginInputData inputData);
}
