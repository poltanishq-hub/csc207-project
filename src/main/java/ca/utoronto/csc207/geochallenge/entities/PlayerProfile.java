package ca.utoronto.csc207.geochallenge.entities;

import java.util.Objects;
import java.util.UUID;

/**
 * Public, provider-independent information about a player.
 *
 * <p>Authentication credentials and access tokens do not belong in this entity. The user ID is the
 * stable identifier shared by results, friendships, and leaderboard features.
 */
public final class PlayerProfile {
  private final UUID userId;
  private final String username;
  private final String displayName;

  /**
   * Creates a public player identity from its ID, username, and display name.
   *
   * @param userId ID of the player whose data is being accessed
   * @param username public username that identifies the player
   * @param displayName public name shown to other players
   */
  public PlayerProfile(UUID userId, String username, String displayName) {
    this.userId = Objects.requireNonNull(userId, "User ID is required.");
    this.username = requireNonBlank(username, "Username is required.");
    this.displayName = requireNonBlank(displayName, "Display name is required.");
  }

  private static String requireNonBlank(String value, String message) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalArgumentException(message);
    }
    return value.trim();
  }

  /**
   * Returns the user ID.
   *
   * @return player's stable account ID
   */
  public UUID getUserId() {
    return userId;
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
}
