package ca.utoronto.csc207.geochallenge.usecases.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for provider-independent account-input rules. */
class AuthenticationInputValidatorTest {
  @Test
  void acceptsRegistrationAtEveryInclusiveBoundary() {
    String username = "abc";
    String displayName = repeat('n', 64);

    assertEquals(
        List.of(),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                username, displayName, "player@example.com", "password".toCharArray())));
    assertEquals(
        List.of(),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                repeat('u', 24), "Player", "player@example.com", "password".toCharArray())));
  }

  @Test
  void rejectsRegistrationWhenAnyRequiredFieldBreaksItsContract() {
    assertEquals(
        List.of(AuthenticationFailure.INVALID_USERNAME),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData("ab", "Player", "player@example.com", "password".toCharArray())));
    assertEquals(
        List.of(AuthenticationFailure.INVALID_DISPLAY_NAME),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                "valid_name", "   ", "player@example.com", "password".toCharArray())));
    assertEquals(
        List.of(AuthenticationFailure.INVALID_DISPLAY_NAME),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                "valid_name", repeat('n', 65), "player@example.com", "password".toCharArray())));
    assertEquals(
        List.of(AuthenticationFailure.INVALID_EMAIL),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                "valid_name", "Player", "not-an-email", "password".toCharArray())));
    assertEquals(
        List.of(AuthenticationFailure.INVALID_PASSWORD),
        AuthenticationInputValidator.registrationFailures(
            new RegisterInputData(
                "valid_name", "Player", "player@example.com", "short".toCharArray())));
    assertEquals(
        List.of(AuthenticationFailure.INVALID_INPUT),
        AuthenticationInputValidator.registrationFailures(null));
  }

  @Test
  void acceptsOnlyWellFormedEmailAndEightCharacterPasswordForLogin() {
    assertTrue(
        AuthenticationInputValidator.isValidLogin(
            new LoginInputData("player@example.com", "password".toCharArray())));
    assertFalse(
        AuthenticationInputValidator.isValidLogin(
            new LoginInputData("player@example.com", "short".toCharArray())));
    assertFalse(
        AuthenticationInputValidator.isValidLogin(
            new LoginInputData("missing-at-sign", "password".toCharArray())));
    assertFalse(AuthenticationInputValidator.isValidLogin(null));
  }

  private static String repeat(char character, int count) {
    return String.valueOf(character).repeat(count);
  }
}
