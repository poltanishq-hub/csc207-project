package ca.utoronto.csc207.geochallenge.interface_adapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.ResultViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.GetDailyResultOutputData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for ChallengePresenter: does it format the text correctly? */
class ChallengePresenterTest {

    private ResultViewModel viewModel;
    private ChallengePresenter presenter;
    private AtomicInteger refreshCount;

    @BeforeEach
    void setUp() {
        viewModel = new ResultViewModel();
        presenter = new ChallengePresenter(viewModel);
        refreshCount = new AtomicInteger();
        viewModel.addPropertyChangeListener(e -> refreshCount.incrementAndGet());
    }

    private void showSampleResult() {
        presenter.prepareSuccessView(new GetDailyResultOutputData(sampleDailyResult()));
    }

    @Test
    void success_formatsTotalMaxAndDate() {
        showSampleResult();

        assertEquals("17,890", viewModel.getTotalScore());
        assertEquals("25,000", viewModel.getMaxScore());
        assertEquals("2026-11-23", viewModel.getDate());
        assertEquals("", viewModel.getMessage());
        assertFalse(viewModel.isSaveFailed());
    }

    @Test
    void success_makesFiveRowsInRoundOrder() {
        showSampleResult();

        assertEquals(5, viewModel.getRows().size());
        for (int i = 0; i < 5; i++) {
            assertEquals(i + 1, viewModel.getRows().get(i).getRoundNumber());
        }
    }

    @Test
    void success_formatsEachRowAsDisplayText() {
        showSampleResult();

        ResultViewModel.RoundRow first = viewModel.getRows().get(0);
        assertEquals("48.86, 2.35", first.getGuess());
        assertEquals("3 km", first.getDistance());
        assertEquals("4,992", first.getPoints());

        ResultViewModel.RoundRow last = viewModel.getRows().get(4);
        assertEquals("12,541 km", last.getDistance());
        assertEquals("0", last.getPoints());
    }

    @Test
    void success_tellsTheViewToRefreshOnce() {
        showSampleResult();

        assertEquals(1, refreshCount.get());
    }

    @Test
    void fail_showsTheMessageAndNoData() {
        presenter.prepareFailView("No completed result found for this date.");

        assertEquals("No completed result found for this date.", viewModel.getMessage());
        assertEquals("", viewModel.getTotalScore());
        assertTrue(viewModel.getRows().isEmpty());
        assertEquals(1, refreshCount.get());
    }

    @Test
    void fail_afterSuccess_clearsTheOldResult() {
        showSampleResult();

        presenter.prepareFailView("Could not load your results. Please try again.");

        assertTrue(viewModel.getRows().isEmpty());
        assertEquals("", viewModel.getTotalScore());
        assertEquals("", viewModel.getDate());
        assertEquals("Could not load your results. Please try again.", viewModel.getMessage());
    }

    @Test
    void success_showsAMissedRoundAsNoGuess() {
        List<RoundResult> rounds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            rounds.add(new RoundResult(i + 1, LOCATION_IDS[i],
                    new GeoPoint(GUESSES[i][0], GUESSES[i][1]), DISTANCES_KM[i], SCORES[i]));
        }
        rounds.add(RoundResult.missed(5, "loc-5"));
        DailyResult result = new DailyResult(null, USER_ID, DATE, rounds, 17890,
                Instant.parse("2026-11-23T15:30:00Z"));

        presenter.prepareSuccessView(new GetDailyResultOutputData(result));

        ResultViewModel.RoundRow last = viewModel.getRows().get(4);
        assertEquals("No guess", last.getGuess());
        assertEquals("—", last.getDistance());
        assertEquals("0", last.getPoints());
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
}
