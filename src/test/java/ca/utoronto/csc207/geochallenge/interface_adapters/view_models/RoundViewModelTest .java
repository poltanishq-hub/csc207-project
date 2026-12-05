package ca.utoronto.csc207.geochallenge.interface_adapters.view_models;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Unit tests for RoundViewModel (the data behind the round-reveal screen). */
class RoundViewModelTest {

    private RoundViewModel viewModel;

    @BeforeEach
    void setUp() {
        viewModel = new RoundViewModel();
    }

    @Test
    void newRoundViewModel_hasEmptyTextAndNextRoundButton() {
        assertEquals("", viewModel.getRoundLabel());
        assertEquals("", viewModel.getTargetName());
        assertEquals("", viewModel.getGuess());
        assertEquals("", viewModel.getDistance());
        assertEquals("", viewModel.getPoints());
        assertEquals("Next round", viewModel.getNextButtonText());
    }

    @Test
    void settersStoreEachValueForTheGetters() {
        viewModel.setRoundLabel("Round 2 of 5");
        viewModel.setTargetName("Shibuya Crossing, Tokyo");
        viewModel.setGuess("35.01, 135.77");
        viewModel.setDistance("395 km");
        viewModel.setPoints("4,180");
        viewModel.setNextButtonText("See final results");

        assertEquals("Round 2 of 5", viewModel.getRoundLabel());
        assertEquals("Shibuya Crossing, Tokyo", viewModel.getTargetName());
        assertEquals("35.01, 135.77", viewModel.getGuess());
        assertEquals("395 km", viewModel.getDistance());
        assertEquals("4,180", viewModel.getPoints());
        assertEquals("See final results", viewModel.getNextButtonText());
    }

    @Test
    void fireRoundChanged_notifiesListenerWithTheRoundChangedEvent() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.fireRoundChanged();

        assertEquals(1, events.size());
        assertEquals(RoundViewModel.ROUND_CHANGED, events.get(0).getPropertyName());
        assertSame(viewModel, events.get(0).getNewValue());
    }

    @Test
    void fireRoundChanged_notifiesEveryListener() {
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();
        viewModel.addPropertyChangeListener(e -> first.add(e.getPropertyName()));
        viewModel.addPropertyChangeListener(e -> second.add(e.getPropertyName()));

        viewModel.fireRoundChanged();

        assertEquals(1, first.size());
        assertEquals(1, second.size());
    }

    @Test
    void changingTheFieldsAloneDoesNotNotifyAnyone() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.setRoundLabel("Round 3 of 5");
        viewModel.setPoints("100");

        assertEquals(0, events.size());
    }

    @Test
    void eachFireRoundChanged_sendsAnotherNotification() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(events::add);

        viewModel.fireRoundChanged();
        viewModel.fireRoundChanged();

        assertEquals(2, events.size());
    }
}