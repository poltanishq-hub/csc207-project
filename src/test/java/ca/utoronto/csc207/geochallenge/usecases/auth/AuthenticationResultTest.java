package ca.utoronto.csc207.geochallenge.usecases.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuthenticationResultTest {
  @Test
  void successContainsOnlyTheAuthenticatedProfile() {
    PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "explorer", "Explorer");

    AuthenticationResult result = AuthenticationResult.success(profile);

    assertTrue(result.isSuccess());
    assertEquals(profile, result.getPlayerProfile().orElseThrow());
    assertFalse(result.getFailure().isPresent());
  }

  @Test
  void failureContainsOnlySafeFailureType() {
    AuthenticationResult result =
        AuthenticationResult.failure(AuthenticationFailure.INVALID_CREDENTIALS);

    assertFalse(result.isSuccess());
    assertFalse(result.getPlayerProfile().isPresent());
    assertEquals(AuthenticationFailure.INVALID_CREDENTIALS, result.getFailure().orElseThrow());
  }
}
