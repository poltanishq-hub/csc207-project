package ca.utoronto.csc207.geochallenge.usecases.auth;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.Objects;
import java.util.Optional;

/** Result returned by an authentication provider without provider-specific response details. */
public final class AuthenticationResult {
  private final PlayerProfile playerProfile;
  private final AuthenticationFailure failure;

  private AuthenticationResult(PlayerProfile playerProfile, AuthenticationFailure failure) {
    this.playerProfile = playerProfile;
    this.failure = failure;
  }

  /** Creates a successful authentication result for the given profile. */
  public static AuthenticationResult success(PlayerProfile playerProfile) {
    return new AuthenticationResult(
        Objects.requireNonNull(playerProfile, "Player profile is required."), null);
  }

  /** Creates an unsuccessful result with the reason the presenter may report. */
  public static AuthenticationResult failure(AuthenticationFailure failure) {
    return new AuthenticationResult(null, Objects.requireNonNull(failure, "Failure is required."));
  }

  public boolean isSuccess() {
    return playerProfile != null;
  }

  public Optional<PlayerProfile> getPlayerProfile() {
    return Optional.ofNullable(playerProfile);
  }

  public Optional<AuthenticationFailure> getFailure() {
    return Optional.ofNullable(failure);
  }
}
