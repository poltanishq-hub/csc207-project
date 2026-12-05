package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.RoundResultPresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.RoundViewModel;
import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class RoundRevealDisplayTest {
    @Test
    void standaloneRevealReplacesPreviousGuessWhenAFinalRoundTimesOut() throws Exception {
        AtomicInteger advances = new AtomicInteger();
        RoundViewModel model = new RoundViewModel();
        RoundResultPresenter presenter = new RoundResultPresenter(model);
        RoundResultView view = onEdt(() -> new RoundResultView(model, advances::incrementAndGet));
        presenter.present(new RoundResult(4, "london-whitehall", new GeoPoint(51.5, -0.13), 10, 4980));
        await("fourth round", () -> hasLabel(view, "Round 4 of 5"));
        assertTrue(onEdt(() -> hasLabel(view, "Actual location: Whitehall, London")));
        assertTrue(onEdt(() -> hasLabel(view, String.format("Distance: %,.1f km", 10.0))));
        click(view, "Next round");
        presenter.present(RoundResult.missed(5, "toronto-university"));
        await("fifth round", () -> hasLabel(view, "Round 5 of 5"));
        assertTrue(onEdt(() -> hasLabel(view, "Actual location: University Avenue, Toronto")));
        assertTrue(onEdt(() -> hasLabel(view, "Your guess: No guess")));
        assertTrue(onEdt(() -> hasLabel(view, "Distance: —")));
        assertTrue(onEdt(() -> hasLabel(view, "Points: 0")));
        click(view, "View final results");
        assertEquals(2, advances.get());
    }
}
