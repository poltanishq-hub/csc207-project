package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Presenter boundary for logout outcomes. */
public interface LogoutOutputBoundary {
  /** Presents a successful logout. */
  void prepareSuccessView();

  /**
   * Presents the reason the logout attempt failed.
   *
   * @param failure reason the operation failed
   */
  void prepareFailView(AuthenticationFailure failure);
}
