package ca.utoronto.csc207.geochallenge.usecases.auth;

/** Expected authentication failures that can be mapped to safe UI messages. */
public enum AuthenticationFailure {
  /** The submitted account details failed validation. */
  INVALID_INPUT,
  /** The submitted username has an invalid format. */
  INVALID_USERNAME,
  /** The submitted display name failed validation. */
  INVALID_DISPLAY_NAME,
  /** The submitted email address has an invalid format. */
  INVALID_EMAIL,
  /** The submitted password failed validation. */
  INVALID_PASSWORD,
  /** The requested public username is unavailable. */
  USERNAME_UNAVAILABLE,
  /** The requested email address is unavailable for registration. */
  EMAIL_UNAVAILABLE,
  /** The provider rejected the sign-in credentials. */
  INVALID_CREDENTIALS,
  /** The authentication service could not complete the request. */
  SERVICE_UNAVAILABLE,
  /** Authentication failed without a more specific category. */
  UNEXPECTED_FAILURE
}
