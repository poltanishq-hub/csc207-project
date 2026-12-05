package ca.utoronto.csc207.geochallenge.use_cases.leaderboard;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryLeaderboardRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GetLeaderboardInteractorTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

    @Test
    void loadsGlobalLeaderboardSuccessfully() {
        InMemoryFriendshipRepository friendshipRepo = new InMemoryFriendshipRepository();
        InMemoryLeaderboardRepository leaderboardRepo = new InMemoryLeaderboardRepository(friendshipRepo);
        UUID user1 = UUID.randomUUID();
        leaderboardRepo.registerProfile(new PlayerProfile(user1, "alice", "Alice"));
        leaderboardRepo.addResult(sampleResult(user1, 4200));

        RecordingPresenter presenter = new RecordingPresenter();
        GetLeaderboardInteractor interactor = new GetLeaderboardInteractor(leaderboardRepo, presenter);

        interactor.execute(new GetLeaderboardInputData(user1, DATE, LeaderboardScope.GLOBAL));

        assertNull(presenter.error);
        assertNotNull(presenter.outputData);
        assertEquals(1, presenter.outputData.getEntries().size());
        assertEquals(LeaderboardScope.GLOBAL, presenter.outputData.getScope());
    }

    @Test
    void loadsFriendsLeaderboardExcludingStrangers() {
        InMemoryFriendshipRepository friendshipRepo = new InMemoryFriendshipRepository();
        InMemoryLeaderboardRepository leaderboardRepo = new InMemoryLeaderboardRepository(friendshipRepo);
        UUID me = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        leaderboardRepo.registerProfile(new PlayerProfile(me, "me", "Me"));
        leaderboardRepo.registerProfile(new PlayerProfile(stranger, "stranger", "Stranger"));
        leaderboardRepo.addResult(sampleResult(me, 3000));
        leaderboardRepo.addResult(sampleResult(stranger, 5000));

        RecordingPresenter presenter = new RecordingPresenter();
        GetLeaderboardInteractor interactor = new GetLeaderboardInteractor(leaderboardRepo, presenter);

        interactor.execute(new GetLeaderboardInputData(me, DATE, LeaderboardScope.FRIENDS));

        assertNull(presenter.error);
        assertEquals(1, presenter.outputData.getEntries().size());
        assertEquals("me", presenter.outputData.getEntries().get(0).getUsername());
    }

    @Test
    void rejectsFriendsLeaderboardWhenUnauthenticated() {
        InMemoryLeaderboardRepository leaderboardRepo =
                new InMemoryLeaderboardRepository(new InMemoryFriendshipRepository());
        RecordingPresenter presenter = new RecordingPresenter();
        GetLeaderboardInteractor interactor = new GetLeaderboardInteractor(leaderboardRepo, presenter);

        interactor.execute(new GetLeaderboardInputData(null, DATE, LeaderboardScope.FRIENDS));

        assertNull(presenter.outputData);
        assertEquals("Please log in to view your friends leaderboard.", presenter.error);
    }

    @Test
    void mapsRepositoryFailureToSafeErrorMessage() {
        LeaderboardRepository failingRepo = new LeaderboardRepository() {
            @Override
            public List<LeaderboardEntry> globalLeaderboard(LocalDate date) {
                throw new RuntimeException("Secret DB connection string leaked");
            }

            @Override
            public List<LeaderboardEntry> friendsLeaderboard(UUID userId, LocalDate date) {
                throw new RuntimeException("Secret DB connection string leaked");
            }
        };

        RecordingPresenter presenter = new RecordingPresenter();
        GetLeaderboardInteractor interactor = new GetLeaderboardInteractor(failingRepo, presenter);

        interactor.execute(new GetLeaderboardInputData(UUID.randomUUID(), DATE, LeaderboardScope.GLOBAL));

        assertNull(presenter.outputData);
        assertEquals("Could not load the leaderboard. Please try again.", presenter.error);
    }

    private static DailyResult sampleResult(UUID userId, int scorePerRound) {
        List<RoundResult> rounds = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            rounds.add(new RoundResult(i, "loc_" + i, new GeoPoint(43.6, -79.4), 10.0, scorePerRound));
        }
        return new DailyResult(null, userId, DATE, rounds, scorePerRound * 5, Instant.now());
    }

    private static final class RecordingPresenter implements GetLeaderboardOutputBoundary {
        private GetLeaderboardOutputData outputData;
        private String error;

        @Override
        public void prepareSuccessView(GetLeaderboardOutputData outputData) {
            this.outputData = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
        }
    }
}
