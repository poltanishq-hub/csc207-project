package ca.utoronto.csc207.geochallenge.use_cases.auth;

/** Credentials whose stored password can be erased when an authentication attempt ends. */
interface PasswordCredentials {
    void clearPassword();
}
