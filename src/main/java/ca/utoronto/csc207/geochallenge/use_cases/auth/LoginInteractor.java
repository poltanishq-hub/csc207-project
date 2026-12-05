package ca.utoronto.csc207.geochallenge.use_cases.auth;

/** Logs in a player through an authentication gateway and starts their local session. */
public final class LoginInteractor
        extends AuthenticationInteractor<LoginInputData, LoginRequest, LoginOutputBoundary>
        implements LoginInputBoundary {

    public LoginInteractor(AuthGateway authGateway, UserSession userSession,
                           LoginOutputBoundary presenter) {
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
