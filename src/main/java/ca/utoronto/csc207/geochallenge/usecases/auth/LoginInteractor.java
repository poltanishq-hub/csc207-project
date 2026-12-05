package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Logs in a player through an authentication gateway and starts their local session. */
public final class LoginInteractor
    extends AuthenticationInteractor<LoginInputData, LoginRequest, LoginOutputBoundary>
    implements LoginInputBoundary {

  /**
   * Connects sign-in to the authentication provider, local session, and presenter.
   *
   * @param authGateway provider used to authenticate the player
   * @param userSession local session that holds the signed-in player's profile
   * @param presenter receives the authentication outcome and prepares user feedback
   */
  public LoginInteractor(
      AuthGateway authGateway, UserSession userSession, LoginOutputBoundary presenter) {
    super(authGateway, userSession, presenter);
  }

  @Override
  boolean validateInput(LoginInputData input) {
    if (AuthenticationInputValidator.isValidLogin(input)) {
      return true;
    }
    presenter.prepareFailView(AuthenticationFailure.INVALID_INPUT);
    return false;
  }

  @Override
  LoginRequest createRequest(LoginInputData input) {
    return new LoginRequest(input.getEmail().trim(), input.getPassword());
  }

  @Override
  AuthenticationResult authenticate(AuthGateway gateway, LoginRequest request) {
    return gateway.login(request);
  }
}
