package ca.utoronto.csc207.geochallenge.usecases.auth;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.Objects;

/** Template Method for authenticating a player and starting their local session. */
abstract class AuthenticationInteractor<
    InputT extends PasswordCredentials,
    RequestT extends PasswordCredentials,
    PresenterT extends AuthenticationOutputBoundary> {
  private final AuthGateway gateway;
  private final UserSession session;
  final PresenterT presenter;

  AuthenticationInteractor(AuthGateway gateway, UserSession session, PresenterT presenter) {
    this.gateway = Objects.requireNonNull(gateway, "Auth gateway is required.");
    this.session = Objects.requireNonNull(session, "User session is required.");
    this.presenter = Objects.requireNonNull(presenter, "Presenter is required.");
  }

  /**
   * Validates the submitted credentials, presents the outcome, and clears the password.
   *
   * @param input submitted credentials, whose stored password is cleared when the attempt ends
   */
  public final void execute(InputT input) {
    try {
      if (validateInput(input)) {
        authenticateAndPresent(createRequest(input));
      }
    } finally {
      if (input != null) {
        input.clearPassword();
      }
    }
  }

  /** Reports operation-specific validation failures and returns whether to proceed. */
  abstract boolean validateInput(InputT input);

  abstract RequestT createRequest(InputT input);

  abstract AuthenticationResult authenticate(AuthGateway gateway, RequestT request);

  private void authenticateAndPresent(RequestT request) {
    try {
      presentResult(authenticate(gateway, request));
    } catch (RuntimeException exception) {
      presenter.prepareFailView(AuthenticationFailure.SERVICE_UNAVAILABLE);
    } finally {
      request.clearPassword();
    }
  }

  private void presentResult(AuthenticationResult result) {
    if (result == null) {
      presenter.prepareFailView(AuthenticationFailure.UNEXPECTED_FAILURE);
    } else if (result.isSuccess()) {
      PlayerProfile profile = result.getPlayerProfile().orElseThrow();
      session.start(profile);
      presenter.prepareSuccessView(new AuthenticationOutputData(profile));
    } else {
      presenter.prepareFailView(
          result.getFailure().orElse(AuthenticationFailure.UNEXPECTED_FAILURE));
    }
  }
}
