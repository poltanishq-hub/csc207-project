package ca.utoronto.csc207.geochallenge.interfaceadapters.controllers;

import ca.utoronto.csc207.geochallenge.usecases.auth.LoginInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginInputData;
import ca.utoronto.csc207.geochallenge.usecases.auth.LogoutInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegisterInputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegisterInputData;
import java.util.Arrays;
import java.util.Objects;

/** Translates account-form actions into use-case input data. */
public final class AuthController {
  private final RegisterInputBoundary registerUseCase;
  private final LoginInputBoundary loginUseCase;
  private final LogoutInputBoundary logoutUseCase;

  /**
   * Connects the account forms to the registration, login, and logout use cases.
   *
   * @param registerUseCase use case for creating an account
   * @param loginUseCase use case for signing in
   * @param logoutUseCase use case for ending the session
   */
  public AuthController(
      RegisterInputBoundary registerUseCase,
      LoginInputBoundary loginUseCase,
      LogoutInputBoundary logoutUseCase) {
    this.registerUseCase =
        Objects.requireNonNull(registerUseCase, "Register use case is required.");
    this.loginUseCase = Objects.requireNonNull(loginUseCase, "Login use case is required.");
    this.logoutUseCase = Objects.requireNonNull(logoutUseCase, "Logout use case is required.");
  }

  /**
   * Submits the player's sign-up details for registration.
   *
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public void register(String username, String displayName, String email, char[] password) {
    try {
      registerUseCase.execute(new RegisterInputData(username, displayName, email, password));
    } finally {
      clearPassword(password);
    }
  }

  /**
   * Submits the email and password for sign-in.
   *
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public void login(String email, char[] password) {
    try {
      loginUseCase.execute(new LoginInputData(email, password));
    } finally {
      clearPassword(password);
    }
  }

  /** Requests sign-out for the current session. */
  public void logout() {
    logoutUseCase.execute();
  }

  private static void clearPassword(char[] password) {
    if (password != null) {
      Arrays.fill(password, '\0');
    }
  }
}
