package ca.utoronto.csc207.geochallenge.use_cases.auth;

/** Expected authentication failures that can be mapped to safe UI messages. */
public enum AuthenticationFailure {
    INVALID_INPUT,
    INVALID_USERNAME,
    INVALID_DISPLAY_NAME,
    INVALID_EMAIL,
    INVALID_PASSWORD,
    USERNAME_UNAVAILABLE,
    EMAIL_UNAVAILABLE,
    INVALID_CREDENTIALS,
    SERVICE_UNAVAILABLE,
    UNEXPECTED_FAILURE
}
