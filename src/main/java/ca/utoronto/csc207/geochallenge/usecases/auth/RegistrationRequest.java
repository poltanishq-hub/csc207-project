package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.Arrays;

/**
 * Short-lived registration credentials sent to an authentication provider.
 *
 * <p>The password is copied defensively and is intentionally omitted from {@code toString}. Callers
 * should clear the request after the provider call completes.
 */
public final class RegistrationRequest implements PasswordCredentials {
  private final String username;
  private final String displayName;
  private final String email;
  private final char[] password;

  /**
   * Copies the sign-up details into a request for the authentication provider.
   *
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public RegistrationRequest(String username, String displayName, String email, char[] password) {
    this.username = username;
    this.displayName = displayName;
    this.email = email;
    this.password = password == null ? null : Arrays.copyOf(password, password.length);
  }

  /**
   * Returns the username.
   *
   * @return public username used to identify the player
   */
  public String getUsername() {
    return username;
  }

  /**
   * Returns the display name.
   *
   * @return name shown to other players
   */
  public String getDisplayName() {
    return displayName;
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
