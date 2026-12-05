package ca.utoronto.csc207.geochallenge.integration;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.AuthController;
import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.AppNavigator;
import ca.utoronto.csc207.geochallenge.interface_adapters.navigation.AppScreen;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.AuthPresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LoginViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.RegisterViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthGateway;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthenticationFailure;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthenticationResult;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LoginInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LoginRequest;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LogoutInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.RegisterInteractor;
import ca.utoronto.csc207.geochallenge.use_cases.auth.RegistrationRequest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In-process end-to-end tests for the account-access slice.
 *
 * <p>These compose the real controller, interactors, presenter, view models, and session. The
 * provider remains a fake because real Supabase calls require a disposable configured project.</p>
 */
class AuthFlowIntegrationTest {
    @Test
    void signupListsEachInvalidFieldAndUpdatesTheFeedbackAfterCorrections() {
        InProcessGateway gateway = new InProcessGateway();
        gateway.registrationResult = AuthenticationResult.success(profile());
        AuthFixture fixture = fixture(gateway);

        fixture.controller.register("A!", " ", "invalid", "short".toCharArray());

        assertEquals(String.join("\n",
                "Use 3–24 lowercase letters, digits, or underscores for your username.",
                "Enter a nonblank display name of up to 64 characters.",
                "Enter an email address like name@example.com (up to 254 characters).",
                "Use at least 8 characters for your password."), fixture.registerViewModel.getErrorMessage());
        assertNull(gateway.registrationRequest);

        fixture.controller.register("traveler_1", "Traveler", "traveler@example.com", "short".toCharArray());
        assertEquals("Use at least 8 characters for your password.", fixture.registerViewModel.getErrorMessage());
        assertNull(gateway.registrationRequest);
        assertNull(fixture.navigator.lastScreen);

        fixture.controller.register("traveler_1", "Traveler", "traveler@example.com", "password1".toCharArray());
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
    void rejectedLoginStaysOnLoginAndNeverStartsASession() {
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
        assertEquals("Signed out locally, but the server could not be reached.",
                fixture.loginViewModel.getErrorMessage());
    }

    private static AuthFixture fixture(InProcessGateway gateway) {
        InMemoryUserSession session = new InMemoryUserSession();
        LoginViewModel loginViewModel = new LoginViewModel();
        RegisterViewModel registerViewModel = new RegisterViewModel();
        RecordingNavigator navigator = new RecordingNavigator();
        AuthPresenter presenter = new AuthPresenter(loginViewModel, registerViewModel, navigator);
        AuthController controller = new AuthController(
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

        AuthFixture(AuthController controller, InMemoryUserSession session,
                    LoginViewModel loginViewModel, RegisterViewModel registerViewModel,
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
