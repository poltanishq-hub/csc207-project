package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Credentials whose stored password can be erased when an authentication attempt ends. */
interface PasswordCredentials {
  void clearPassword();
}
