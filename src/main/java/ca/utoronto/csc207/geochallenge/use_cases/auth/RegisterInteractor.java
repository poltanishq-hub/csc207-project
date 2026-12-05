package ca.utoronto.csc207.geochallenge.use_cases.auth;

import java.util.List;

/** Registers a player through an authentication gateway and starts their local session. */
public final class RegisterInteractor
        extends AuthenticationInteractor<RegisterInputData, RegistrationRequest, RegisterOutputBoundary>
        implements RegisterInputBoundary {

    public RegisterInteractor(AuthGateway authGateway, UserSession userSession,
                           RegisterOutputBoundary presenter) {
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
        return new RegistrationRequest(input.getUsername().trim(), input.getDisplayName().trim(),
                input.getEmail().trim(), input.getPassword());
    }

    @Override
    AuthenticationResult authenticate(AuthGateway gateway, RegistrationRequest request) {
        return gateway.register(request);
    }
}
