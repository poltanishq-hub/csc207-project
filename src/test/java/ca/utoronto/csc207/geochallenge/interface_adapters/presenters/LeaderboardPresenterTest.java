package ca.utoronto.csc207.geochallenge.interface_adapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.LeaderboardViewModel.LeaderboardRow;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.GetLeaderboardOutputData;
import ca.utoronto.csc207.geochallenge.use_cases.leaderboard.LeaderboardScope;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaderboardPresenterTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

    @Test
    void formatsEntriesWithRoundScoresAndHighlightsCurrentUser() {
        LeaderboardViewModel viewModel = new LeaderboardViewModel();
        AtomicBoolean fired = new AtomicBoolean(false);
        viewModel.addPropertyChangeListener(evt -> {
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
        DailyResult dailyResult = new DailyResult(
                null, currentUserId, DATE, rounds, 20015, Instant.parse("2026-11-29T18:00:00Z"));
        LeaderboardEntry entry = new LeaderboardEntry(1, "alice", "Alice", dailyResult);

        presenter.prepareSuccessView(new GetLeaderboardOutputData(
                DATE, LeaderboardScope.GLOBAL, List.of(entry), currentUserId));

        assertTrue(fired.get());
        assertEquals("", viewModel.getErrorMessage());
        assertEquals(1, viewModel.getRows().size());

        LeaderboardRow row = viewModel.getRows().get(0);
        assertTrue(row.isCurrentUser());
        assertEquals(List.of(4001, 4002, 4003, 4004, 4005), row.getRoundScores());
        assertEquals("12.3 km", row.getRoundDetails().get(0).getDistanceText());
        assertEquals(20015, row.getTotalScore());
    }

    @Test
    void setsExplicitEmptyMessageForFriendsLeaderboard() {
        LeaderboardViewModel viewModel = new LeaderboardViewModel();
        LeaderboardPresenter presenter = new LeaderboardPresenter(viewModel);

        presenter.prepareSuccessView(new GetLeaderboardOutputData(
                DATE, LeaderboardScope.FRIENDS, Collections.emptyList(), UUID.randomUUID()));

        assertTrue(viewModel.getRows().isEmpty());
        assertEquals("No friends have completed today's challenge yet.", viewModel.getEmptyMessage());
    }
}
