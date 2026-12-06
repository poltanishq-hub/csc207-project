package ca.utoronto.csc207.geochallenge.frameworksanddrivers.views;

import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.await;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.click;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.hasLabel;
import static ca.utoronto.csc207.geochallenge.testing.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.RoundResultPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundOutputData;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RoundRevealDisplayTest {
  @Test
  void standaloneRevealReplacesPreviousGuessWhenFinalRoundTimesOut() throws Exception {
    AtomicInteger advances = new AtomicInteger();
    RoundViewModel model = new RoundViewModel();
    RoundResultPresenter presenter = new RoundResultPresenter(model, Runnable::run);
    RoundResultView view = onEdt(() -> new RoundResultView(model, advances::incrementAndGet));
    presenter.roundFinished(
        new FinishRoundOutputData(
            new RoundResult(4, "london-whitehall", new GeoPoint(51.5, -0.13), 10, 4980),
            "Whitehall, London",
            5));
    await("fourth round", () -> hasLabel(view, "Round 4 of 5"));
    assertTrue(onEdt(() -> hasLabel(view, "Actual location: Whitehall, London")));
    assertTrue(onEdt(() -> hasLabel(view, String.format("Distance: %,.1f km", 10.0))));
    click(view, "Next round");
    presenter.roundFinished(
        new FinishRoundOutputData(
            RoundResult.missed(5, "toronto-university"), "University Avenue, Toronto", 5));
    await("fifth round", () -> hasLabel(view, "Round 5 of 5"));
    assertTrue(onEdt(() -> hasLabel(view, "Actual location: University Avenue, Toronto")));
    assertTrue(onEdt(() -> hasLabel(view, "Your guess: No guess")));
    assertTrue(onEdt(() -> hasLabel(view, "Distance: —")));
    assertTrue(onEdt(() -> hasLabel(view, "Points: 0")));
    click(view, "View final results");
    assertEquals(2, advances.get());
  }
}
