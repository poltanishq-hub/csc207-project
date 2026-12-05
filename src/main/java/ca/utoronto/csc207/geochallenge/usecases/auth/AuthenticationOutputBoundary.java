package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Outcomes shared by login and registration. */
interface AuthenticationOutputBoundary {
  void prepareSuccessView(AuthenticationOutputData outputData);

  void prepareFailView(AuthenticationFailure failure);
}
