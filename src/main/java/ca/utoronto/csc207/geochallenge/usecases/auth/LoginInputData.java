package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.Arrays;

/** Data submitted by a returning player attempting to log in. */
public final class LoginInputData implements PasswordCredentials {
  private final String email;
  private final char[] password;

  /**
   * Captures the email and a defensive copy of the submitted password.
   *
   * @param email email address supplied for authentication
   * @param password submitted password characters
   */
  public LoginInputData(String email, char[] password) {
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
