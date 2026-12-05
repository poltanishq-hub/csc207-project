package com.example.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DailyGameSessionTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC);
  private final LocalDate dateInToronto = LocalDate.of(2026, 12, 4);

  @Test
  void differentPlayersAndRetriesResolveTheSameFiveDailyImageIds() {
    DailyGameSession first =
        new DailyGameSession(UUID.randomUUID(), clock, new InMemoryResultRepository());
    DailyGameSession second =
        new DailyGameSession(UUID.randomUUID(), clock, new InMemoryResultRepository());
    assertEquals(5, new HashSet<>(ChallengeTarget.forDate(dateInToronto)).size());
    assertNotEquals(
        ChallengeTarget.forDate(dateInToronto), ChallengeTarget.forDate(dateInToronto.plusDays(1)));
    for (int i = 5; i >= 1; i--) {
      assertEquals(first.target(i), second.target(i));
      assertEquals(ChallengeTarget.forDate(dateInToronto).get(i - 1), first.target(i));
    }
  }

  @Test
  void rejectsRepeatedAndSkippedGuessesWithoutConsumingTheNextRound() {
    DailyGameSession session =
        new DailyGameSession(UUID.randomUUID(), clock, new InMemoryResultRepository());
    GeoPoint target = new GeoPoint(20, 30);
    session.finishRound(1, target, target);

    assertThrows(IllegalStateException.class, () -> session.finishRound(1, null, target));
    assertThrows(IllegalStateException.class, () -> session.finishRound(3, null, target));
    assertEquals(2, session.finishRound(2, target, target).getRoundNumber());
    for (int round = 3; round <= 5; round++) {
      session.finishRound(round, target, target);
    }

    assertEquals(25000, session.save().getTotalScore());
  }

  @Test
  void persistsTheFinishedGameWithItsOriginalDayPlayerTargetsAndMissedRound() {
    UUID player = UUID.randomUUID();
    InMemoryResultRepository repo = new InMemoryResultRepository();
    DailyGameSession session = new DailyGameSession(player, clock, repo);
    assertThrows(IllegalStateException.class, session::save);
    GeoPoint target = new GeoPoint(20, 30);
    for (int i = 1; i <= 4; i++) {
      session.finishRound(i, target, target);
    }
    session.finishRound(5, null, target);
    session.save();

    DailyResult saved = repo.resultFor(player, dateInToronto).orElseThrow();
    assertEquals(20000, saved.getTotalScore());
    assertEquals(session.target(5).id, saved.getRoundResults().get(4).getLocationId());
    assertNull(saved.getRoundResults().get(4).getGuess());
    assertEquals(20, saved.getRoundResults().get(0).getGuess().getLatitude());
    assertEquals(0, saved.getRoundResults().get(0).getDistanceKm());
    assertEquals(saved.getId(), session.save().getId());
    assertThrows(IllegalStateException.class, () -> session.finishRound(6, target, target));
  }
}
