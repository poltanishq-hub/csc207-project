package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.button;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import ca.utoronto.csc207.geochallenge.GameComposition;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.testing.OfflineRoundMap;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.io.IOException;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PlayRoundScreenTest {
  private final UUID player = UUID.randomUUID();
  private final Clock clock =
      Clock.fixed(java.time.Instant.parse("2026-12-04T12:00:00Z"), java.time.ZoneOffset.UTC);
  private final InMemoryResultRepository results = new InMemoryResultRepository();
  private final java.time.LocalDate day = java.time.LocalDate.now(clock);
  private final AtomicBoolean left = new AtomicBoolean();
  private ChallengeGameView screen;
  private OfflineRoundMap map;

  @AfterEach
  void leaveGame() throws Exception {
    if (screen != null && !left.get()) {
      click(screen, "Return home");
    }
    if (map != null) {
      map.close();
    }
  }

  @Test
  void connectionAndUnreadablePhotoCanBeRetriedWithoutAdvancingTheRound() throws Exception {
    AtomicInteger opens = new AtomicInteger();
    AtomicInteger loads = new AtomicInteger();
    screen =
        onEdt(
            () ->
                GameComposition.createGame(
                    player,
                    clock,
                    results,
                    () ->
                        target -> {
                          assertEquals(ChallengeTarget.forDate(day).get(0).id, target.id);
                          if (loads.incrementAndGet() == 1) {
                            return new RoundPhotoSource.Photo(
                                new byte[0], OfflineRoundMap.POSITION);
                          }
                          return OfflineRoundMap.photo();
                        },
                    changed -> {
                      if (opens.incrementAndGet() == 1) {
                        throw new IOException("local map unavailable");
                      }
                      map = new OfflineRoundMap(changed);
                      return map;
                    },
                    () -> left.set(true),
                    result -> fail("unfinished game opened results")));
    await(
        "local map failure", () -> hasLabel(screen, "Could not open the guess map. Please retry."));
    click(screen, "Retry");
    await(
        "unreadable photo",
        () ->
            hasLabel(
                screen, "Photo unavailable. Check your connection and Mapillary access token."));
    click(screen, "Retry");
    await("round one ready", () -> button(screen, "Show map").isEnabled());
    assertTrue(onEdt(() -> hasLabel(screen, "Round 1 of 5")));
    assertFalse(onEdt(() -> button(screen, "Confirm guess").isEnabled()));
    click(screen, "Return home");
    assertTrue(left.get());
    assertTrue(results.resultFor(player, day).isEmpty());
    assertEquals(2, opens.get());
    assertEquals(2, loads.get());
  }

  @Test
  void distantSecondGuessRevealsScoreAndAllowsRoundThree() throws Exception {
    GeoPoint tokyo = new GeoPoint(35.66, 139.70);
    RoundPhotoSource.Photo photo = new RoundPhotoSource.Photo(OfflineRoundMap.photo().image, tokyo);
    screen =
        onEdt(
            () ->
                GameComposition.createGame(
                    player,
                    clock,
                    results,
                    () -> target -> photo,
                    changed -> map = new OfflineRoundMap(changed),
                    () -> left.set(true),
                    result -> fail("unfinished game opened results")));
    confirmMapGuess(tokyo);
    click(screen, "Next round");
    GeoPoint berlin = new GeoPoint(52.510, 13.403);
    confirmMapGuess(berlin);
    assertTrue(onEdt(() -> hasLabel(screen, "Points: 207")));
    click(screen, "Next round");
    await(
        "round three ready",
        () -> hasLabel(screen, "Round 3 of 5") && button(screen, "Show map").isEnabled());
  }

  @Test
  void retriesPhotoConfigurationWithoutStartingAnotherMapOrRound() throws Exception {
    AtomicInteger initializations = new AtomicInteger();
    AtomicInteger openedMaps = new AtomicInteger();
    screen =
        onEdt(
            () ->
                GameComposition.createGame(
                    player,
                    clock,
                    results,
                    () -> {
                      if (initializations.incrementAndGet() == 1) {
                        throw new IllegalStateException("Missing photo token");
                      }
                      return target -> OfflineRoundMap.photo();
                    },
                    changed -> {
                      openedMaps.incrementAndGet();
                      return map = new OfflineRoundMap(changed);
                    },
                    () -> left.set(true),
                    result -> fail("Game is unfinished")));
    await("configuration error", () -> hasLabel(screen, "Missing photo token"));
    click(screen, "Retry");
    await("first round ready", () -> button(screen, "Show map").isEnabled());
    assertTrue(onEdt(() -> hasLabel(screen, "Round 1 of 5")));
    assertEquals(1, openedMaps.get());
    assertEquals(2, initializations.get());
  }

  private void confirmMapGuess(GeoPoint guess) throws Exception {
    await("photo ready", () -> button(screen, "Show map").isEnabled());
    click(screen, "Show map");
    onEdt(
        () -> {
          map.select(guess);
          return null;
        });
    await("guess ready", () -> button(screen, "Confirm guess").isEnabled());
    click(screen, "Confirm guess");
  }

  @Test
  void embeddedMapFailurePausesConfirmationAndRetryPreservesRoundAndSelection() throws Exception {
    screen =
        onEdt(
            () ->
                GameComposition.createGame(
                    player,
                    clock,
                    results,
                    () -> target -> OfflineRoundMap.photo(),
                    changed -> {
                      map = new OfflineRoundMap(changed);
                      map.setAvailable(false);
                      return map;
                    },
                    () -> left.set(true),
                    result -> fail("only one round was played")));
    await("photo", () -> button(screen, "Show map").isEnabled());
    onEdt(
        () -> {
          map.select(OfflineRoundMap.POSITION);
          return null;
        });
    await("selection", () -> button(screen, "Confirm guess").isEnabled());
    click(screen, "Show map");
    await(
        "failed embedded map",
        () ->
            hasLabel(
                screen,
                "Map unavailable. The timer is paused. Retry the map to continue this round."));
    assertFalse(onEdt(() -> button(screen, "Confirm guess").isEnabled()));
    map.setAvailable(true);
    click(screen, "Retry map");
    await("map recovery", () -> button(screen, "Confirm guess").isEnabled());
    assertTrue(onEdt(() -> hasLabel(screen, "Round 1 of 5")));
    click(screen, "Show photo");
    click(screen, "Show map");
    click(screen, "Confirm guess");
    assertTrue(
        onEdt(
            () ->
                hasLabel(screen, "Actual location: " + ChallengeTarget.forDate(day).get(0).name)));
    click(screen, "Next round");
    await("second photo", () -> button(screen, "Show map").isEnabled());
    assertTrue(onEdt(() -> hasLabel(screen, "Round 2 of 5")));
    assertFalse(onEdt(() -> button(screen, "Confirm guess").isEnabled()));
  }
}
