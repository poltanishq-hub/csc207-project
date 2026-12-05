package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Outcomes shared by login and registration. */
interface AuthenticationOutputBoundary {
  /**
   * Presents the profile established by a successful authentication attempt.
   *
   * @param outputData result of the use case, ready for presentation
   */
  void prepareSuccessView(AuthenticationOutputData outputData);

  /**
   * Presents the authentication failure to the player.
   *
   * @param failure reason the operation failed
   */
  void prepareFailView(AuthenticationFailure failure);
}
