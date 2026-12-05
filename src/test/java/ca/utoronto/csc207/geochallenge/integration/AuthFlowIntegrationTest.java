package ca.utoronto.csc207.geochallenge.integration;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.button;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.components;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.HomeView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.LoginView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.RegisterView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interfaceadapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.AuthPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LoginViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RegisterViewModel;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthGateway;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthenticationFailure;
import ca.utoronto.csc207.geochallenge.usecases.auth.AuthenticationResult;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.LoginRequest;
import ca.utoronto.csc207.geochallenge.usecases.auth.LogoutInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegisterInteractor;
import ca.utoronto.csc207.geochallenge.usecases.auth.RegistrationRequest;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

/**
 * In-process end-to-end tests for the account-access slice.
 *
 * <p>These compose the real controller, interactors, presenter, view models, and session. The
 * provider remains a fake because real Supabase calls require a disposable configured project.
 */
class AuthFlowIntegrationTest {
  @Test
  void signupListsEachInvalidFieldAndUpdatesTheFeedbackAfterCorrections() {
    InProcessGateway gateway = new InProcessGateway();
    gateway.registrationResult = AuthenticationResult.success(profile());
    AuthFixture fixture = fixture(gateway);

    fixture.controller.register("A!", " ", "invalid", "short".toCharArray());

    assertEquals(
        String.join(
            "\n",
            "Use 3–24 lowercase letters, digits, or underscores for your username.",
            "Enter a nonblank display name of up to 64 characters.",
            "Enter an email address like name@example.com (up to 254 characters).",
            "Use at least 8 characters for your password."),
        fixture.registerViewModel.getErrorMessage());
    assertNull(gateway.registrationRequest);

    fixture.controller.register(
        "traveler_1", "Traveler", "traveler@example.com", "short".toCharArray());
    assertEquals(
        "Use at least 8 characters for your password.",
        fixture.registerViewModel.getErrorMessage());
    assertNull(gateway.registrationRequest);
    assertNull(fixture.navigator.lastScreen);

    fixture.controller.register(
        "traveler_1", "Traveler", "traveler@example.com", "password1".toCharArray());
    assertTrue(fixture.registerViewModel.getErrorMessage().isEmpty());
    assertEquals(AppScreen.HOME, fixture.navigator.lastScreen);
  }

  @Test
  void registrationThenLogoutTraversesEveryLayerAndClearsSensitiveState() {
    PlayerProfile profile = profile();
    InProcessGateway gateway = new InProcessGateway();
    gateway.registrationResult = AuthenticationResult.success(profile);
    AuthFixture fixture = fixture(gateway);
    char[] password = "password1".toCharArray();

    fixture.controller.register(" traveler_1 ", " Traveler ", " traveler@example.com ", password);

    assertEquals("traveler_1", gateway.registrationRequest.getUsername());
    assertEquals("Traveler", gateway.registrationRequest.getDisplayName());
    assertEquals("traveler@example.com", gateway.registrationRequest.getEmail());
    assertEquals(profile, fixture.session.currentUser().orElseThrow());
    assertEquals(AppScreen.HOME, fixture.navigator.lastScreen);
    assertEquals("", fixture.registerViewModel.getErrorMessage());
    assertArrayEquals(new char[9], password);

    fixture.controller.logout();

    assertTrue(gateway.logoutCalled);
    assertFalse(fixture.session.currentUser().isPresent());
    assertEquals(AppScreen.LOGIN, fixture.navigator.lastScreen);
    assertEquals("", fixture.loginViewModel.getErrorMessage());
  }

  @Test
  void rejectedLoginStaysOnLoginAndNeverStartsSession() {
    InProcessGateway gateway = new InProcessGateway();
    gateway.loginResult = AuthenticationResult.failure(AuthenticationFailure.INVALID_CREDENTIALS);
    AuthFixture fixture = fixture(gateway);
    char[] password = "incorrect".toCharArray();

    fixture.controller.login("player@example.com", password);

    assertEquals("player@example.com", gateway.loginRequest.getEmail());
    assertFalse(fixture.session.currentUser().isPresent());
    assertEquals("Email or password is incorrect.", fixture.loginViewModel.getErrorMessage());
    assertNull(fixture.navigator.lastScreen);
    assertArrayEquals(new char[9], password);
  }

  @Test
  void failedProviderLogoutStillEndsTheLocalSessionAndReturnsToLogin() {
    PlayerProfile profile = profile();
    InProcessGateway gateway = new InProcessGateway();
    gateway.loginResult = AuthenticationResult.success(profile);
    gateway.throwOnLogout = true;
    AuthFixture fixture = fixture(gateway);

    fixture.controller.login("player@example.com", "password1".toCharArray());
    fixture.controller.logout();

    assertFalse(fixture.session.currentUser().isPresent());
    assertEquals(AppScreen.LOGIN, fixture.navigator.lastScreen);
    assertEquals(
        "Signed out locally, but the server could not be reached.",
        fixture.loginViewModel.getErrorMessage());
  }

  @Test
  void registrationFormShowsFieldFeedbackThenSignsInAndClearsThePassword() throws Exception {
    InProcessGateway gateway = new InProcessGateway();
    gateway.registrationResult = AuthenticationResult.success(profile());
    AuthFixture fixture = fixture(gateway);
    RegisterView form =
        onEdt(
            () ->
                new RegisterView(fixture.controller, fixture.navigator, fixture.registerViewModel));
    final JTextArea feedback = onEdt(() -> components(form, JTextArea.class).get(0));
    assertFalse(onEdt(feedback::isVisible));
    click(form, "Back to log in");
    assertEquals(AppScreen.LOGIN, fixture.navigator.lastScreen);
    click(form, "Create account");
    await(
        "registration feedback",
        () ->
            button(form, "Create account").isEnabled()
                && feedback.isVisible()
                && feedback.getText().contains("Enter an email address"));
    assertFalse(onEdt(feedback::isFocusable));
    assertFalse(onEdt(feedback::isEditable));
    assertFalse(fixture.session.currentUser().isPresent());

    onEdt(
        () -> {
          List<JTextField> fields = components(form, JTextField.class);
          fields.get(0).setText("traveler_1");
          fields.get(1).setText("Traveler");
          fields.get(2).setText("traveler@example.com");
          fields.get(3).setText("password1");
          button(form, "Create account").doClick(0);
          assertFalse(button(form, "Back to log in").isEnabled());
          assertEquals(0, components(form, JPasswordField.class).get(0).getPassword().length);
          return null;
        });
    await("registration completion", () -> button(form, "Create account").isEnabled());
    assertEquals(AppScreen.HOME, fixture.navigator.lastScreen);
    assertEquals("traveler@example.com", gateway.registrationRequest.getEmail());
    assertEquals("Traveler", gateway.registrationRequest.getDisplayName());
    assertEquals("traveler_1", fixture.session.currentUser().orElseThrow().getUsername());
    assertFalse(onEdt(feedback::isVisible));
  }

  @Test
  void loginFormRecoversFromRejectedCredentialsAndHomeCanNavigateAndLogOut() throws Exception {
    InProcessGateway gateway = new InProcessGateway();
    gateway.loginResult = AuthenticationResult.failure(AuthenticationFailure.INVALID_CREDENTIALS);
    AuthFixture fixture = fixture(gateway);
    LoginView login =
        onEdt(() -> new LoginView(fixture.controller, fixture.navigator, fixture.loginViewModel));
    click(login, "Create an account");
    assertEquals(AppScreen.REGISTER, fixture.navigator.lastScreen);
    onEdt(
        () -> {
          components(login, JTextField.class).get(0).setText("traveler@example.com");
          components(login, JPasswordField.class).get(0).setText("incorrect");
          button(login, "Log in").doClick(0);
          assertFalse(button(login, "Create an account").isEnabled());
          assertEquals(0, components(login, JPasswordField.class).get(0).getPassword().length);
          return null;
        });
    await(
        "failed login",
        () ->
            button(login, "Log in").isEnabled()
                && hasLabel(login, "Email or password is incorrect."));
    assertFalse(fixture.session.currentUser().isPresent());
    gateway.loginResult = AuthenticationResult.success(profile());
    onEdt(
        () -> {
          JPasswordField password = components(login, JPasswordField.class).get(0);
          password.setText("password1");
          password.postActionEvent();
          assertFalse(button(login, "Log in").isEnabled());
          return null;
        });
    await("successful login", () -> button(login, "Log in").isEnabled());
    assertEquals(AppScreen.HOME, fixture.navigator.lastScreen);
    HomeView home =
        onEdt(
            () ->
                new HomeView(
                    fixture.controller,
                    fixture.session,
                    Clock.systemUTC(),
                    () -> fixture.navigator.show(AppScreen.GAME),
                    fixture.navigator));
    assertTrue(onEdt(() -> hasLabel(home, "Welcome, Traveler! (@traveler_1)")));
    click(home, "Leaderboards");
    assertEquals(AppScreen.LEADERBOARD, fixture.navigator.lastScreen);
    click(home, "Friends");
    assertEquals(AppScreen.FRIENDS, fixture.navigator.lastScreen);
    click(home, "Log out");
    await("logout", () -> button(home, "Log out").isEnabled());
    assertEquals(AppScreen.LOGIN, fixture.navigator.lastScreen);
    assertFalse(fixture.session.currentUser().isPresent());
  }

  private static AuthFixture fixture(InProcessGateway gateway) {
    InMemoryUserSession session = new InMemoryUserSession();
    LoginViewModel loginViewModel = new LoginViewModel();
    RegisterViewModel registerViewModel = new RegisterViewModel();
    RecordingNavigator navigator = new RecordingNavigator();
    AuthPresenter presenter = new AuthPresenter(loginViewModel, registerViewModel, navigator);
    AuthController controller =
        new AuthController(
            new RegisterInteractor(gateway, session, presenter.registerOutputBoundary()),
            new LoginInteractor(gateway, session, presenter.loginOutputBoundary()),
            new LogoutInteractor(gateway, session, presenter.logoutOutputBoundary()));
    return new AuthFixture(controller, session, loginViewModel, registerViewModel, navigator);
  }

  private static PlayerProfile profile() {
    return new PlayerProfile(UUID.randomUUID(), "traveler_1", "Traveler");
  }

  private static final class AuthFixture {
    private final AuthController controller;
    private final InMemoryUserSession session;
    private final LoginViewModel loginViewModel;
    private final RegisterViewModel registerViewModel;
    private final RecordingNavigator navigator;

    AuthFixture(
        AuthController controller,
        InMemoryUserSession session,
        LoginViewModel loginViewModel,
        RegisterViewModel registerViewModel,
        RecordingNavigator navigator) {
      this.controller = controller;
      this.session = session;
      this.loginViewModel = loginViewModel;
      this.registerViewModel = registerViewModel;
      this.navigator = navigator;
    }
  }

  private static final class RecordingNavigator implements AppNavigator {
    private AppScreen lastScreen;

    @Override
    public void show(AppScreen screen) {
      lastScreen = screen;
    }
  }

  private static final class InProcessGateway implements AuthGateway {
    private AuthenticationResult registrationResult;
    private AuthenticationResult loginResult;
    private RegistrationRequest registrationRequest;
    private LoginRequest loginRequest;
    private boolean logoutCalled;
    private boolean throwOnLogout;

    @Override
    public AuthenticationResult register(RegistrationRequest request) {
      registrationRequest = request;
      return registrationResult;
    }

    @Override
    public AuthenticationResult login(LoginRequest request) {
      loginRequest = request;
      return loginResult;
    }

    @Override
    public void logout() {
      logoutCalled = true;
      if (throwOnLogout) {
        throw new IllegalStateException("Provider unavailable");
      }
    }
  }
}
