package com.example.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.DailyGameController;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundOutputData;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DailyGameSessionTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC);
  private final LocalDate dateInToronto = LocalDate.of(2026, 12, 4);

  private final List<ChallengeTarget> requested = new ArrayList<>();
  private final List<FinishRoundOutputData> reveals = new ArrayList<>();
  private DailyResult saved;
  private final DailyGameOutputBoundary output =
      new DailyGameOutputBoundary() {
        public void roundFinished(FinishRoundOutputData result) {
          reveals.add(result);
        }

        public void gameSaved(DailyResult result) {
          saved = result;
        }

        public void savedGameChecked(Optional<DailyResult> result) {
          throw new AssertionError();
        }

        public void photoLoaded(RoundPhotoSource.Photo photo) {}

        public void lookupFailed() {
          throw new AssertionError();
        }

        public void photoFailed(String reason) {
          throw new AssertionError(reason);
        }

        public void saveFailed() {
          throw new AssertionError();
        }
      };

  private DailyGameController game(UUID player, InMemoryResultRepository results) {
    return new DailyGameController(
        new DailyGameSession(
            player,
            clock,
            results,
            () ->
                target -> {
                  requested.add(target);
                  return new RoundPhotoSource.Photo(new byte[0], target.searchPoint);
                },
            output));
  }

  @Test
  void confirmingGuessPublishesItsCaptureDistanceAndTargetThroughTheBoundary() {
    DailyGameController controller = game(UUID.randomUUID(), new InMemoryResultRepository());
    GeoPoint capture = new GeoPoint(0, 0);
    GeoPoint guess = new GeoPoint(0, Math.toDegrees(1000.0 / 6371.0));

    controller.finishRound(1, guess, capture);

    assertEquals(1, reveals.size());
    FinishRoundOutputData reveal = reveals.get(0);
    assertEquals(1, reveal.round);
    assertEquals(5, reveal.totalRounds);
    assertEquals(guess, reveal.guess);
    assertEquals(ChallengeTarget.forDate(dateInToronto).get(0).name, reveal.targetName);
    assertEquals(1000.0, reveal.distanceKm, 1e-8);
    assertEquals(4804, reveal.score);
  }

  @Test
  void differentPlayersAndRetriesResolveTheSameFiveDailyImageIds() {
    DailyGameController first = game(UUID.randomUUID(), new InMemoryResultRepository());
    DailyGameController second = game(UUID.randomUUID(), new InMemoryResultRepository());
    assertEquals(5, new HashSet<>(ChallengeTarget.forDate(dateInToronto)).size());
    assertNotEquals(
        ChallengeTarget.forDate(dateInToronto), ChallengeTarget.forDate(dateInToronto.plusDays(1)));
    for (int i = 5; i >= 1; i--) {
      first.loadPhoto(i);
      second.loadPhoto(i);
      assertEquals(
          List.of(
              ChallengeTarget.forDate(dateInToronto).get(i - 1),
              ChallengeTarget.forDate(dateInToronto).get(i - 1)),
          requested);
      requested.clear();
    }
  }

  @Test
  void rejectsRepeatedAndSkippedGuessesWithoutConsumingTheNextRound() {
    DailyGameController session = game(UUID.randomUUID(), new InMemoryResultRepository());
    GeoPoint target = new GeoPoint(20, 30);
    session.finishRound(1, target, target);

    assertThrows(IllegalStateException.class, () -> session.finishRound(1, null, target));
    assertThrows(IllegalStateException.class, () -> session.finishRound(3, null, target));
    session.finishRound(2, target, target);
    assertEquals(2, reveals.size());
    assertEquals(2, reveals.get(1).round);
    for (int round = 3; round <= 5; round++) {
      session.finishRound(round, target, target);
    }

    session.saveGame();
    assertEquals(25000, saved.getTotalScore());
  }

  @Test
  void persistsTheFinishedGameWithItsOriginalDayPlayerTargetsAndMissedRound() {
    UUID player = UUID.randomUUID();
    InMemoryResultRepository repo = new InMemoryResultRepository();
    DailyGameController session = game(player, repo);
    assertThrows(IllegalStateException.class, session::saveGame);
    GeoPoint target = new GeoPoint(20, 30);
    for (int i = 1; i <= 4; i++) {
      session.finishRound(i, target, target);
    }
    session.finishRound(5, null, target);
    session.saveGame();

    DailyResult saved = repo.resultFor(player, dateInToronto).orElseThrow();
    assertEquals(20000, saved.getTotalScore());
    assertEquals(
        ChallengeTarget.forDate(dateInToronto).get(4).id,
        saved.getRoundResults().get(4).getLocationId());
    assertNull(saved.getRoundResults().get(4).getGuess());
    assertEquals(20, saved.getRoundResults().get(0).getGuess().getLatitude());
    assertEquals(0, saved.getRoundResults().get(0).getDistanceKm());
    session.saveGame();
    assertEquals(saved.getId(), this.saved.getId());
    assertThrows(IllegalStateException.class, () -> session.finishRound(6, target, target));
  }
}
