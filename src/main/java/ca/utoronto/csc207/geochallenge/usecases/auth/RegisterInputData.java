package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.Arrays;

/** Data submitted by a player attempting to create an account. */
public final class RegisterInputData implements PasswordCredentials {
  private final String username;
  private final String displayName;
  private final String email;
  private final char[] password;

  /**
   * Captures the submitted profile details and a defensive copy of the password.
   *
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public RegisterInputData(String username, String displayName, String email, char[] password) {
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
   * Returns the password.
   *
   * @return copy of the submitted password characters, or {@code null} if absent
   */
  public char[] getPassword() {
    return password == null ? null : Arrays.copyOf(password, password.length);
  }

  /** Overwrites the in-memory password after the use case finishes. */
  @Override
  public void clearPassword() {
    if (password != null) {
      Arrays.fill(password, '\0');
    }
  }
}
