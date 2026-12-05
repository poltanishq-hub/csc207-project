package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.List;

/** Registers a player through an authentication gateway and starts their local session. */
public final class RegisterInteractor
    extends AuthenticationInteractor<RegisterInputData, RegistrationRequest, RegisterOutputBoundary>
    implements RegisterInputBoundary {

  /**
   * Connects sign-up to the authentication provider, local session, and presenter.
   *
   * @param authGateway provider used to authenticate the player
   * @param userSession local session that holds the signed-in player's profile
   * @param presenter receives the authentication outcome and prepares user feedback
   */
  public RegisterInteractor(
      AuthGateway authGateway, UserSession userSession, RegisterOutputBoundary presenter) {
    super(authGateway, userSession, presenter);
  }

  @Override
  boolean validateInput(RegisterInputData input) {
    List<AuthenticationFailure> failures = AuthenticationInputValidator.registrationFailures(input);
    if (failures.isEmpty()) {
      return true;
    }
    presenter.prepareValidationFailure(failures);
    return false;
  }

  @Override
  RegistrationRequest createRequest(RegisterInputData input) {
    return new RegistrationRequest(
        input.getUsername().trim(),
        input.getDisplayName().trim(),
        input.getEmail().trim(),
        input.getPassword());
  }

  @Override
  AuthenticationResult authenticate(AuthGateway gateway, RegistrationRequest request) {
    return gateway.register(request);
  }
}
