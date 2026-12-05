package ca.utoronto.csc207.geochallenge.interface_adapters.view_models;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the two view models. */
class ResultViewModelTest {

    @Test
    void newResultViewModel_startsEmpty() {
        ResultViewModel vm = new ResultViewModel();

        assertEquals("", vm.getTotalScore());
        assertEquals("", vm.getMessage());
        assertTrue(vm.getRows().isEmpty());
        assertFalse(vm.isSaveFailed());
    }

    @Test
    void fireResultChanged_notifiesListenersWithTheRightEventName() {
        ResultViewModel vm = new ResultViewModel();
        List<String> names = new ArrayList<>();
        vm.addPropertyChangeListener(e -> names.add(e.getPropertyName()));

        vm.fireResultChanged();

        assertEquals(1, names.size());
        assertEquals(ResultViewModel.RESULT_CHANGED, names.get(0));
    }

    @Test
    void roundRow_returnsWhatItWasGiven() {
        ResultViewModel.RoundRow row =
                new ResultViewModel.RoundRow(2, "Tokyo", "35.01, 135.77", "395 km", "4,180");

        assertEquals(2, row.getRoundNumber());
        assertEquals("Tokyo", row.getTargetName());
        assertEquals("35.01, 135.77", row.getGuess());
        assertEquals("395 km", row.getDistance());
        assertEquals("4,180", row.getPoints());
    }

    @Test
    void roundViewModel_notifiesListenersAndKeepsItsText() {
        RoundViewModel vm = new RoundViewModel();
        AtomicInteger events = new AtomicInteger();
        vm.addPropertyChangeListener(e -> events.incrementAndGet());

        vm.setRoundLabel("Round 5 of 5");
        vm.setNextButtonText("See final results");
        vm.fireRoundChanged();

        assertEquals(1, events.get());
        assertEquals("Round 5 of 5", vm.getRoundLabel());
        assertEquals("See final results", vm.getNextButtonText());
    }
}
