package ca.utoronto.csc207.geochallenge.use_cases.auth;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;

import java.util.Objects;

/** Template Method for authenticating a player and starting their local session. */
abstract class AuthenticationInteractor<Input extends PasswordCredentials, Request extends PasswordCredentials,
        Presenter extends AuthenticationOutputBoundary> {
    private final AuthGateway gateway;
    private final UserSession session;
    final Presenter presenter;

    AuthenticationInteractor(AuthGateway gateway, UserSession session, Presenter presenter) {
        this.gateway = Objects.requireNonNull(gateway, "Auth gateway is required.");
        this.session = Objects.requireNonNull(session, "User session is required.");
        this.presenter = Objects.requireNonNull(presenter, "Presenter is required.");
    }

    public final void execute(Input input) {
        try {
            if (validateInput(input)) {
                authenticateAndPresent(createRequest(input));
            }
        }
        finally {
            if (input != null) {
                input.clearPassword();
            }
        }
    }

    /** Reports operation-specific validation failures and returns whether to proceed. */
    abstract boolean validateInput(Input input);

    abstract Request createRequest(Input input);

    abstract AuthenticationResult authenticate(AuthGateway gateway, Request request);

    private void authenticateAndPresent(Request request) {
        try {
            presentResult(authenticate(gateway, request));
        }
        catch (RuntimeException exception) {
            presenter.prepareFailView(AuthenticationFailure.SERVICE_UNAVAILABLE);
        }
        finally {
            request.clearPassword();
        }
    }

    private void presentResult(AuthenticationResult result) {
        if (result == null) {
            presenter.prepareFailView(AuthenticationFailure.UNEXPECTED_FAILURE);
        }
        else if (result.isSuccess()) {
            PlayerProfile profile = result.getPlayerProfile().orElseThrow();
            session.start(profile);
            presenter.prepareSuccessView(new AuthenticationOutputData(profile));
        }
        else {
            presenter.prepareFailView(result.getFailure().orElse(AuthenticationFailure.UNEXPECTED_FAILURE));
        }
    }
}
