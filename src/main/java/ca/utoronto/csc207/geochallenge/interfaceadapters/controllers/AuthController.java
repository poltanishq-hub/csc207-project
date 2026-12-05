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

  /** Connects the account forms to the registration, login, and logout use cases. */
  public AuthController(
      RegisterInputBoundary registerUseCase,
      LoginInputBoundary loginUseCase,
      LogoutInputBoundary logoutUseCase) {
    this.registerUseCase =
        Objects.requireNonNull(registerUseCase, "Register use case is required.");
    this.loginUseCase = Objects.requireNonNull(loginUseCase, "Login use case is required.");
    this.logoutUseCase = Objects.requireNonNull(logoutUseCase, "Logout use case is required.");
  }

  /** Submits the player's sign-up details for registration. */
  public void register(String username, String displayName, String email, char[] password) {
    try {
      registerUseCase.execute(new RegisterInputData(username, displayName, email, password));
    } finally {
      clearPassword(password);
    }
  }

  /** Submits the email and password for sign-in. */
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
