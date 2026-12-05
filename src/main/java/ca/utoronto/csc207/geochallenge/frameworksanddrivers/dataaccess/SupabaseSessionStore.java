package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import java.util.Optional;

/**
 * Outer-layer in-memory holder for the active Supabase JWT access token.
 *
 * <p>Tokens exist only in memory for authenticated Supabase PostgREST calls and are never written
 * to disk.
 */
public final class SupabaseSessionStore {
  private String accessToken;

  public synchronized void setAccessToken(String accessToken) {
    this.accessToken =
        (accessToken == null || accessToken.trim().isEmpty()) ? null : accessToken.trim();
  }

  public synchronized Optional<String> getAccessToken() {
    return Optional.ofNullable(accessToken);
  }

  /** Discards the saved access token. */
  public synchronized void clear() {
    accessToken = null;
  }
}
