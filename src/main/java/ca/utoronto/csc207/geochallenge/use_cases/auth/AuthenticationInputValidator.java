package ca.utoronto.csc207.geochallenge.use_cases.auth;

import java.util.ArrayList;
import java.util.List;

/** Shared, provider-independent validation for account-access input. */
final class AuthenticationInputValidator {
    private static final String USERNAME_PATTERN = "[a-z0-9_]{3,24}";

    private AuthenticationInputValidator() {
    }

    static List<AuthenticationFailure> registrationFailures(RegisterInputData inputData) {
        if (inputData == null) return List.of(AuthenticationFailure.INVALID_INPUT);
        List<AuthenticationFailure> failures = new ArrayList<>();
        if (!isValidUsername(inputData.getUsername())) failures.add(AuthenticationFailure.INVALID_USERNAME);
        if (!isValidDisplayName(inputData.getDisplayName())) failures.add(AuthenticationFailure.INVALID_DISPLAY_NAME);
        if (!isValidEmail(inputData.getEmail())) failures.add(AuthenticationFailure.INVALID_EMAIL);
        if (!isValidPassword(inputData.getPassword())) failures.add(AuthenticationFailure.INVALID_PASSWORD);
        return failures;
    }

    static boolean isValidLogin(LoginInputData inputData) {
        return inputData != null
                && isValidEmail(inputData.getEmail())
                && isValidPassword(inputData.getPassword());
    }

    private static boolean isValidUsername(String username) {
        return username != null && username.trim().matches(USERNAME_PATTERN);
    }

    private static boolean isValidDisplayName(String displayName) {
        return displayName != null
                && !displayName.trim().isEmpty()
                && displayName.trim().length() <= 64;
    }

    private static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String trimmedEmail = email.trim();
        return trimmedEmail.length() <= 254
                && trimmedEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    private static boolean isValidPassword(char[] password) {
        return password != null && password.length >= 8;
    }
}
