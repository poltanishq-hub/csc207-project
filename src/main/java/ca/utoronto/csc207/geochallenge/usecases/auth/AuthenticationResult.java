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

  /**
   * Creates a successful authentication result for the given profile.
   *
   * @param playerProfile public profile of the authenticated player
   * @return the authenticated player's profile wrapped in a successful result
   */
  public static AuthenticationResult success(PlayerProfile playerProfile) {
    return new AuthenticationResult(
        Objects.requireNonNull(playerProfile, "Player profile is required."), null);
  }

  /**
   * Creates an unsuccessful result with the reason the presenter may report.
   *
   * @param failure reason the operation failed
   * @return an unsuccessful result carrying the supplied failure category
   */
  public static AuthenticationResult failure(AuthenticationFailure failure) {
    return new AuthenticationResult(null, Objects.requireNonNull(failure, "Failure is required."));
  }

  /**
   * Indicates whether authentication succeeded.
   *
   * @return whether authentication returned a player profile
   */
  public boolean isSuccess() {
    return playerProfile != null;
  }

  /**
   * Returns the player profile.
   *
   * @return authenticated profile, or empty if the attempt failed
   */
  public Optional<PlayerProfile> getPlayerProfile() {
    return Optional.ofNullable(playerProfile);
  }

  /**
   * Returns the failure.
   *
   * @return failure category, or empty when authentication succeeded
   */
  public Optional<AuthenticationFailure> getFailure() {
    return Optional.ofNullable(failure);
  }
}
