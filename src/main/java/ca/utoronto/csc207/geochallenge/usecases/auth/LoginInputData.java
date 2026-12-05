package ca.utoronto.csc207.geochallenge.usecases.auth;

import java.util.Arrays;

/** Data submitted by a returning player attempting to log in. */
public final class LoginInputData implements PasswordCredentials {
  private final String email;
  private final char[] password;

  /** Captures the email and a defensive copy of the submitted password. */
  public LoginInputData(String email, char[] password) {
    this.email = email;
    this.password = password == null ? null : Arrays.copyOf(password, password.length);
  }

  public String getEmail() {
    return email;
  }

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
