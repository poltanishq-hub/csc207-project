package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LoginViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RegisterViewModel;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthenticationFailure;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthenticationOutputData;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.auth.LogoutOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegisterOutputBoundary;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Presents account-access outcomes as form state and navigation requests. */
public final class AuthPresenter {
  private final LoginViewModel loginViewModel;
  private final RegisterViewModel registerViewModel;
  private final AppNavigator navigator;

  /**
   * Connects authentication outcomes to their form models and screen navigation.
   *
   * @param loginViewModel destination for sign-in feedback
   * @param registerViewModel destination for sign-up feedback
   * @param navigator handles navigation between application screens
   */
  public AuthPresenter(
      LoginViewModel loginViewModel, RegisterViewModel registerViewModel, AppNavigator navigator) {
    this.loginViewModel = Objects.requireNonNull(loginViewModel, "Login view model is required.");
    this.registerViewModel =
        Objects.requireNonNull(registerViewModel, "Register view model is required.");
    this.navigator = Objects.requireNonNull(navigator, "Navigator is required.");
  }

  /**
   * Returns the presenter boundary for sign-up outcomes and field validation.
   *
   * @return output boundary for registration feedback and navigation
   */
  public RegisterOutputBoundary registerOutputBoundary() {
    return new RegisterOutputBoundary() {
      @Override
      public void prepareSuccessView(AuthenticationOutputData outputData) {
        presentRegistrationSuccess(outputData);
      }

      @Override
      public void prepareFailView(AuthenticationFailure failure) {
        presentRegistrationFailure(registrationMessage(failure));
      }

      @Override
      public void prepareValidationFailure(List<AuthenticationFailure> failures) {
        presentRegistrationFailure(
            failures.stream()
                .map(AuthPresenter::registrationMessage)
                .collect(Collectors.joining("\n")));
      }
    };
  }

  /**
   * Returns the presenter boundary for sign-in outcomes.
   *
   * @return output boundary for login feedback and navigation
   */
  public LoginOutputBoundary loginOutputBoundary() {
    return new LoginOutputBoundary() {
      @Override
      public void prepareSuccessView(AuthenticationOutputData outputData) {
        presentLoginSuccess(outputData);
      }

      @Override
      public void prepareFailView(AuthenticationFailure failure) {
        presentLoginFailure(failure);
      }
    };
  }

  /**
   * Returns the presenter boundary for sign-out outcomes.
   *
   * @return output boundary for sign-out feedback and navigation
   */
  public LogoutOutputBoundary logoutOutputBoundary() {
    return new LogoutOutputBoundary() {
      @Override
      public void prepareSuccessView() {
        presentLogoutSuccess();
      }

      @Override
      public void prepareFailView(AuthenticationFailure failure) {
        presentLogoutFailure(failure);
      }
    };
  }

  private void presentRegistrationSuccess(AuthenticationOutputData outputData) {
    Objects.requireNonNull(outputData, "Authentication output is required.");
    registerViewModel.setErrorMessage("");
    registerViewModel.fireStateChanged();
    navigator.show(AppScreen.HOME);
  }

  private void presentRegistrationFailure(String message) {
    registerViewModel.setErrorMessage(message);
    registerViewModel.fireStateChanged();
  }

  private void presentLoginSuccess(AuthenticationOutputData outputData) {
    Objects.requireNonNull(outputData, "Authentication output is required.");
    loginViewModel.setErrorMessage("");
    loginViewModel.fireStateChanged();
    navigator.show(AppScreen.HOME);
  }

  private void presentLoginFailure(AuthenticationFailure failure) {
    loginViewModel.setErrorMessage(loginMessage(failure));
    loginViewModel.fireStateChanged();
  }

  private void presentLogoutSuccess() {
    loginViewModel.setErrorMessage("");
    loginViewModel.fireStateChanged();
    navigator.show(AppScreen.LOGIN);
  }

  private void presentLogoutFailure(AuthenticationFailure failure) {
    loginViewModel.setErrorMessage("Signed out locally, but the server could not be reached.");
    loginViewModel.fireStateChanged();
    navigator.show(AppScreen.LOGIN);
  }

  private static String registrationMessage(AuthenticationFailure failure) {
    if (failure == null) {
      return "We could not create your account. Please try again.";
    }
    switch (failure) {
      case INVALID_USERNAME:
        return "Use 3–24 lowercase letters, digits, or underscores for your username.";
      case INVALID_DISPLAY_NAME:
        return "Enter a nonblank display name of up to 64 characters.";
      case INVALID_EMAIL:
        return "Enter an email address like name@example.com (up to 254 characters).";
      case INVALID_PASSWORD:
        return "Use at least 8 characters for your password.";
      case INVALID_INPUT:
        return "The account details were rejected. Review them and try again.";
      case USERNAME_UNAVAILABLE:
        return "That username is already taken.";
      case EMAIL_UNAVAILABLE:
        return "That email address is already registered.";
      case SERVICE_UNAVAILABLE:
        return "The service is unavailable. Please try again.";
      default:
        return "We could not create your account. Please try again.";
    }
  }

  private static String loginMessage(AuthenticationFailure failure) {
    if (failure == AuthenticationFailure.INVALID_INPUT) {
      return "Enter a valid email address and password.";
    }
    if (failure == AuthenticationFailure.INVALID_CREDENTIALS) {
      return "Email or password is incorrect.";
    }
    if (failure == AuthenticationFailure.SERVICE_UNAVAILABLE) {
      return "The service is unavailable. Please try again.";
    }
    return "We could not log you in. Please try again.";
  }
}
