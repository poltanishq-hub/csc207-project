package ca.utoronto.csc207.geochallenge.use_cases.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for provider-independent account-input rules. */
class AuthenticationInputValidatorTest {
    @Test
    void acceptsRegistrationAtEveryInclusiveBoundary() {
        String username = "abc";
        String displayName = repeat('n', 64);

        assertTrue(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                username, displayName, "player@example.com", "password".toCharArray())));
        assertTrue(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                repeat('u', 24), "Player", "player@example.com", "password".toCharArray())));
    }

    @Test
    void rejectsRegistrationWhenAnyRequiredFieldBreaksItsContract() {
        assertFalse(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                "ab", "Player", "player@example.com", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                "valid_name", "   ", "player@example.com", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                "valid_name", repeat('n', 65), "player@example.com", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                "valid_name", "Player", "not-an-email", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidRegistration(new RegisterInputData(
                "valid_name", "Player", "player@example.com", "short".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidRegistration(null));
    }

    @Test
    void acceptsOnlyAWellFormedEmailAndEightCharacterPasswordForLogin() {
        assertTrue(AuthenticationInputValidator.isValidLogin(
                new LoginInputData("player@example.com", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidLogin(
                new LoginInputData("player@example.com", "short".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidLogin(
                new LoginInputData("missing-at-sign", "password".toCharArray())));
        assertFalse(AuthenticationInputValidator.isValidLogin(null));
    }

    private static String repeat(char character, int count) {
        return String.valueOf(character).repeat(count);
    }
}
