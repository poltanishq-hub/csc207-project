package ca.utoronto.csc207.geochallenge.use_cases.auth;

/** Outcomes shared by login and registration. */
interface AuthenticationOutputBoundary {
    void prepareSuccessView(AuthenticationOutputData outputData);

    void prepareFailView(AuthenticationFailure failure);
}
