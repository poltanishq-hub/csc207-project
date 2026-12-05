package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

/** Selects whether the leaderboard displays all players or only the player and accepted friends. */
public enum LeaderboardScope {
  /** Includes scores from all players for the selected date. */
  GLOBAL,
  /** Includes scores from the player and their accepted friends. */
  FRIENDS
}
