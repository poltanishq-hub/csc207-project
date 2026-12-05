package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.ResultViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.GetDailyResultOutputData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke tests for FinalResultView. These do create Swing components (but show
 * no window), so they count as integration tests, not pure unit tests.
 */
class FinalResultViewTest {

    private ResultViewModel viewModel;
    private ChallengePresenter presenter;
    private FinalResultView view;
    private AtomicBoolean leaderboardClicked;
    private AtomicBoolean homeClicked;

    @BeforeEach
    void setUp() {
        viewModel = new ResultViewModel();
        presenter = new ChallengePresenter(viewModel);
        leaderboardClicked = new AtomicBoolean(false);
        homeClicked = new AtomicBoolean(false);
        view = new FinalResultView(viewModel,
                () -> leaderboardClicked.set(true),
                () -> homeClicked.set(true));
    }

    /** The view refreshes with invokeLater, so wait until the Swing thread has caught up. */
    private void waitForSwing() throws Exception {
        SwingUtilities.invokeAndWait(() -> { });
    }

    /** Finds every component of one type inside a container (searching inside too). */
    private <T extends Component> List<T> findAll(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(findAll((Container) child, type));
            }
        }
        return found;
    }

    private boolean hasLabelWithText(String text) {
        for (JLabel label : findAll(view, JLabel.class)) {
            if (text.equals(label.getText())) {
                return true;
            }
        }
        return false;
    }

    private JButton findButton(String text) {
        for (JButton button : findAll(view, JButton.class)) {
            if (text.equals(button.getText())) {
                return button;
            }
        }
        throw new AssertionError("No button with text: " + text);
    }

    @Test
    void showsTotalAndFiveRowsAfterASuccessfulResult() throws Exception {
        presenter.prepareSuccessView(new GetDailyResultOutputData(sampleDailyResult()));
        waitForSwing();

        JTable table = findAll(view, JTable.class).get(0);
        assertEquals(5, table.getRowCount());
        assertEquals(1, table.getValueAt(0, 0));
        assertEquals("3 km", table.getValueAt(0, 3));
        assertEquals("4,992", table.getValueAt(0, 4));
        assertTrue(hasLabelWithText("17,890 / 25,000"));
    }

    @Test
    void showsTheMessageAndAnEmptyTableWhenThereIsNoResult() throws Exception {
        presenter.prepareFailView("No completed result found for this date.");
        waitForSwing();

        JTable table = findAll(view, JTable.class).get(0);
        assertEquals(0, table.getRowCount());
        assertTrue(hasLabelWithText("No completed result found for this date."));
    }

    @Test
    void buttonsRunTheActionsTheyWereGiven() {
        findButton("Home").doClick();
        findButton("Leaderboard").doClick();

        assertTrue(homeClicked.get());
        assertTrue(leaderboardClicked.get());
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
