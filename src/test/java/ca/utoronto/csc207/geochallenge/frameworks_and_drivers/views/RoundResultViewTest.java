package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views;

import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.RoundViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke tests for RoundResultView. These create real Swing components (but
 * show no window), so they count as integration tests, not pure unit tests.
 */
class RoundResultViewTest {

    private RoundViewModel viewModel;
    private RoundResultView view;
    private AtomicInteger nextClicks;

    @BeforeEach
    void setUp() {
        viewModel = new RoundViewModel();
        nextClicks = new AtomicInteger();
        view = new RoundResultView(viewModel, nextClicks::incrementAndGet);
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

    private JButton nextButton() {
        List<JButton> buttons = findAll(view, JButton.class);
        assertEquals(1, buttons.size());
        return buttons.get(0);
    }

    private void fillViewModelForRound2() {
        viewModel.setRoundLabel("Round 2 of 5");
        viewModel.setTargetName("Shibuya Crossing, Tokyo");
        viewModel.setGuess("35.01, 135.77");
        viewModel.setDistance("395 km");
        viewModel.setPoints("4,180");
        viewModel.setNextButtonText("Next round");
    }

    @Test
    void newView_showsTheMapPlaceholderAndANextRoundButton() {
        assertTrue(hasLabelWithText("Guess and target markers will be shown here"));
        assertEquals("Next round", nextButton().getText());
    }

    @Test
    void afterTheViewModelFires_theLabelsShowTheRoundDetails() throws Exception {
        fillViewModelForRound2();
        viewModel.fireRoundChanged();
        waitForSwing();

        assertTrue(hasLabelWithText("Round 2 of 5"));
        assertTrue(hasLabelWithText("Actual location: Shibuya Crossing, Tokyo"));
        assertTrue(hasLabelWithText("Your guess: 35.01, 135.77"));
        assertTrue(hasLabelWithText("Distance: 395 km"));
        assertTrue(hasLabelWithText("Points: 4,180"));
    }

    @Test
    void onTheLastRound_theButtonSaysSeeFinalResults() throws Exception {
        fillViewModelForRound2();
        viewModel.setRoundLabel("Round 5 of 5");
        viewModel.setNextButtonText("See final results");
        viewModel.fireRoundChanged();
        waitForSwing();

        assertEquals("See final results", nextButton().getText());
    }

    @Test
    void aSecondUpdate_replacesTheFirstOne() throws Exception {
        fillViewModelForRound2();
        viewModel.fireRoundChanged();
        waitForSwing();

        viewModel.setRoundLabel("Round 3 of 5");
        viewModel.setTargetName("CN Tower, Toronto");
        viewModel.fireRoundChanged();
        waitForSwing();

        assertTrue(hasLabelWithText("Round 3 of 5"));
        assertTrue(hasLabelWithText("Actual location: CN Tower, Toronto"));
        assertFalse(hasLabelWithText("Round 2 of 5"));
        assertFalse(hasLabelWithText("Actual location: Shibuya Crossing, Tokyo"));
    }

    @Test
    void clickingTheButton_runsTheActionTheViewWasGiven() {
        nextButton().doClick();
        nextButton().doClick();

        assertEquals(2, nextClicks.get());
    }

    @Test
    void otherPropertyEvents_areIgnored() throws Exception {
        fillViewModelForRound2();

        // Same view, but a different event name: the view must not refresh.
        view.propertyChange(new PropertyChangeEvent(viewModel, "somethingElse", null, viewModel));
        waitForSwing();

        assertFalse(hasLabelWithText("Actual location: Shibuya Crossing, Tokyo"));
        assertFalse(hasLabelWithText("Round 2 of 5"));
    }
}
