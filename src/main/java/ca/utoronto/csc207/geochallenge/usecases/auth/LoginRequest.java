package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.Arrays;

/**
 * Short-lived login credentials sent to an authentication provider.
 *
 * <p>The email field is the provider login identifier; the username remains the public player
 * identifier displayed throughout the application.
 */
public final class LoginRequest implements PasswordCredentials {
  private final String email;
  private final char[] password;

  /**
   * Copies the credentials for a login attempt against the authentication provider.
   *
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public LoginRequest(String email, char[] password) {
    this.email = email;
    this.password = password == null ? null : Arrays.copyOf(password, password.length);
  }

  /**
   * Returns the email.
   *
   * @return email address submitted for authentication
   */
  public String getEmail() {
    return email;
  }

  /**
   * Returns a copy so consumers cannot mutate this request's internal credential.
   *
   * @return a copy of the password characters, or {@code null} if no password was supplied
   */
  public char[] getPassword() {
    return password == null ? null : Arrays.copyOf(password, password.length);
  }

  /** Overwrites the in-memory password after the provider request has finished. */
  @Override
  public void clearPassword() {
    if (password != null) {
      Arrays.fill(password, '\0');
    }
  }
}
