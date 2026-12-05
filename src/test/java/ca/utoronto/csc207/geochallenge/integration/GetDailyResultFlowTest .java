package ca.utoronto.csc207.geochallenge.integration;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.ChallengeController;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.ResultViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.GetDailyResultInteractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests: the real controller, interactor, presenter and view
 * model wired together, with only the database replaced by a fake.
 * No Swing and no network.
 */
class GetDailyResultFlowTest {

    private InMemoryResultRepository repository;
    private ResultViewModel viewModel;
    private ChallengeController controller;

    @BeforeEach
    void setUp() {
        repository = new InMemoryResultRepository();
        viewModel = new ResultViewModel();
        ChallengePresenter presenter = new ChallengePresenter(viewModel);
        GetDailyResultInteractor interactor = new GetDailyResultInteractor(repository, presenter);
        controller = new ChallengeController(interactor);
    }

    @Test
    void savedResult_endsUpAsDisplayTextInTheViewModel() {
        repository.saveCompletedResult(sampleDailyResult());

        controller.viewResults(USER_ID, DATE);

        assertEquals("17,890", viewModel.getTotalScore());
        assertEquals(5, viewModel.getRows().size());
        assertEquals("", viewModel.getMessage());
    }

    @Test
    void resultStaysAvailableOnLaterLookups() {
        repository.saveCompletedResult(sampleDailyResult());

        controller.viewResults(USER_ID, DATE);
        controller.viewResults(USER_ID, DATE);

        assertEquals("17,890", viewModel.getTotalScore());
        assertEquals(5, viewModel.getRows().size());
    }

    @Test
    void playerWithNoResult_seesAMessageAndNoTable() {
        UUID someoneElse = UUID.fromString("00000000-0000-0000-0000-000000000002");
        repository.saveCompletedResult(sampleDailyResult());

        controller.viewResults(someoneElse, DATE);

        assertEquals("No completed result found for this date.", viewModel.getMessage());
        assertTrue(viewModel.getRows().isEmpty());
        assertEquals("", viewModel.getTotalScore());
    }

    @Test
    void repositoryDown_showsAnUnderstandableErrorInsteadOfCrashing() {
        repository.failWith(new RuntimeException("connection refused"));

        controller.viewResults(USER_ID, DATE);

        assertEquals("Could not load your results. Please try again.", viewModel.getMessage());
        assertTrue(viewModel.getRows().isEmpty());
    }

    @Test
    void afterAFailure_aRetrySucceedsAndClearsTheError() {
        repository.saveCompletedResult(sampleDailyResult());
        repository.failWith(new RuntimeException("timeout"));
        controller.viewResults(USER_ID, DATE);

        repository.stopFailing();
        controller.viewResults(USER_ID, DATE);

        assertEquals("", viewModel.getMessage());
        assertEquals("17,890", viewModel.getTotalScore());
        assertEquals(5, viewModel.getRows().size());
    }

    @Test
    void fakeRepository_refusesASecondResultForTheSameUserAndDate() {
        repository.saveCompletedResult(sampleDailyResult());

        assertThrows(IllegalStateException.class,
                () -> repository.saveCompletedResult(sampleDailyResult()));
    }

    // ---------------------------------------------------------------
    // Fake data. CHECK: the GeoPoint constructor below (latitude, longitude) is
    // a guess. If it differs from your real GeoPoint, fix it here.
    // ---------------------------------------------------------------
    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate DATE = LocalDate.of(2026, 11, 23);

    // Five rounds. The scores add up to 17,890.
    private static final String[] LOCATION_IDS = {"loc-1", "loc-2", "loc-3", "loc-4", "loc-5"};
    private static final double[][] GUESSES = {
            {48.86, 2.35}, {35.01, 135.77}, {43.65, -79.38}, {-37.81, 144.96}, {40.71, -74.01}};
    private static final double[] DISTANCES_KM = {3.2, 395.0, 1.4, 713.0, 12541.4};
    private static final int[] SCORES = {4992, 4180, 4998, 3720, 0};

    private static DailyResult sampleDailyResult() {
        return sampleDailyResult(USER_ID, DATE);
    }

    private static DailyResult sampleDailyResult(UUID userId, LocalDate date) {
        List<RoundResult> rounds = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < 5; i++) {
            rounds.add(new RoundResult(i + 1, LOCATION_IDS[i],
                    new GeoPoint(GUESSES[i][0], GUESSES[i][1]), DISTANCES_KM[i], SCORES[i]));
            total += SCORES[i];
        }
        return new DailyResult(null, userId, date, rounds, total,
                Instant.parse("2026-11-23T15:30:00Z"));
    }

    /** A fake repository that keeps results in a Map instead of a database. */
    private static class InMemoryResultRepository implements ResultRepository {

        private final Map<String, DailyResult> store = new HashMap<>();
        private RuntimeException failure = null;

        // What the interactor asked for (so tests can check it).
        UUID lastUserId = null;
        LocalDate lastDate = null;
        int lookupCount = 0;

        /** From now on, every call throws this exception. */
        void failWith(RuntimeException exception) {
            this.failure = exception;
        }

        /** Go back to working normally. */
        void stopFailing() {
            this.failure = null;
        }

        @Override
        public Optional<DailyResult> resultFor(UUID userId, LocalDate date) {
            lookupCount++;
            lastUserId = userId;
            lastDate = date;
            if (failure != null) {
                throw failure;
            }
            return Optional.ofNullable(store.get(userId + "|" + date));
        }

        @Override
        public void saveCompletedResult(DailyResult result) {
            if (failure != null) {
                throw failure;
            }
            String key = result.getUserId() + "|" + result.getChallengeDate();
            if (store.containsKey(key)) {
                throw new IllegalStateException("A result for this user and date already exists.");
            }
            store.put(key, result);
        }
    }
}
