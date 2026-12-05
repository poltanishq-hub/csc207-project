package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.LeaderboardViewModel.LeaderboardRow;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.GetLeaderboardOutputData;
import ca.utoronto.csc207.geochallenge.usecases.leaderboard.LeaderboardScope;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LeaderboardPresenterTest {
  private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

  @Test
  void formatsEntriesWithRoundScoresAndHighlightsCurrentUser() {
    LeaderboardViewModel viewModel = new LeaderboardViewModel();
    AtomicBoolean fired = new AtomicBoolean(false);
    viewModel.addPropertyChangeListener(
        evt -> {
          if (LeaderboardViewModel.LEADERBOARD_STATE_CHANGED.equals(evt.getPropertyName())) {
            fired.set(true);
          }
        });

    LeaderboardPresenter presenter = new LeaderboardPresenter(viewModel);
    UUID currentUserId = UUID.randomUUID();

    List<RoundResult> rounds = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      rounds.add(new RoundResult(i, "loc_" + i, new GeoPoint(43.6, -79.4), 12.34, 4000 + i));
    }
    DailyResult dailyResult =
        new DailyResult(
            null, currentUserId, DATE, rounds, 20015, Instant.parse("2026-11-29T18:00:00Z"));
    LeaderboardEntry entry = new LeaderboardEntry(1, "alice", "Alice", dailyResult);

    presenter.prepareSuccessView(
        new GetLeaderboardOutputData(DATE, LeaderboardScope.GLOBAL, List.of(entry), currentUserId));

    assertTrue(fired.get());
    assertEquals("", viewModel.getErrorMessage());
    assertEquals(1, viewModel.getRows().size());

    LeaderboardRow row = viewModel.getRows().get(0);
    assertTrue(row.isCurrentUser());
    assertEquals(List.of(4001, 4002, 4003, 4004, 4005), row.getRoundScores());
    assertEquals("12.3 km", row.getRoundDetails().get(0).getDistanceText());
    assertEquals(20015, row.getTotalScore());
  }

  @ParameterizedTest
  @CsvSource({
    "GLOBAL, No players have completed this challenge.",
    "FRIENDS, No friends have completed this challenge."
  })
  void showsEmptyMessageForSelectedChallenge(LeaderboardScope scope, String expectedMessage) {
    LeaderboardViewModel viewModel = new LeaderboardViewModel();
    LeaderboardPresenter presenter = new LeaderboardPresenter(viewModel);

    presenter.prepareSuccessView(
        new GetLeaderboardOutputData(DATE, scope, Collections.emptyList(), UUID.randomUUID()));

    assertTrue(viewModel.getRows().isEmpty());
    assertEquals(expectedMessage, viewModel.getEmptyMessage());
  }
}
