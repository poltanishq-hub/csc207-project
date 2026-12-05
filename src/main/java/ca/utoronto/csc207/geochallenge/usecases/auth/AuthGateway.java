package ca.utoronto.csc207.geochallenge.usecases.auth;

/**
 * Boundary to the authentication provider and the public-player-profile store.
 *
 * <p>Implementations belong in an outer layer. They must not persist a plaintext password in an
 * application table or file, and must not expose provider error bodies to callers.
 */
public interface AuthGateway {
  /**
   * Creates an authenticated account and its public player profile.
   *
   * @param request credentials and account details for this authentication operation
   * @return the new player's profile or the reason registration failed
   */
  AuthenticationResult register(RegistrationRequest request);

  /**
   * Authenticates a returning player and retrieves that player's public profile.
   *
   * @param request credentials and account details for this authentication operation
   * @return the signed-in player's profile or the reason authentication failed
   */
  AuthenticationResult login(LoginRequest request);

  /** Invalidates the provider session when the provider requires an explicit sign-out. */
  void logout();
}
