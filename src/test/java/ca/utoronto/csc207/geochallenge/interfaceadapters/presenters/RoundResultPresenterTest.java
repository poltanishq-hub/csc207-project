package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundOutputData;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoundResultPresenterTest {
  @Test
  void publishesOneCompleteRevealForGuessAndOneForMissedRound() {
    RoundViewModel model = new RoundViewModel();
    RoundResultPresenter presenter = new RoundResultPresenter(model, Runnable::run);
    List<List<String>> reveals = new ArrayList<>();
    model.addPropertyChangeListener(
        event -> {
          assertEquals(RoundViewModel.ROUND_CHANGED, event.getPropertyName());
          reveals.add(
              List.of(
                  model.getRoundLabel(),
                  model.getTargetName(),
                  model.getGuess(),
                  model.getDistance(),
                  model.getPoints(),
                  model.getNextButtonText()));
        });

    presenter.roundFinished(
        new FinishRoundOutputData(
            new RoundResult(4, "london-whitehall", new GeoPoint(51.5, -0.1), 2.25, 4994),
            "Whitehall, London",
            5));
    presenter.roundFinished(
        new FinishRoundOutputData(
            RoundResult.missed(5, "paris-rivoli"), "Rue de Rivoli, Paris", 5));

    assertEquals(
        List.of(
            List.of(
                "Round 4 of 5",
                "Whitehall, London",
                String.format("%.3f°, %.3f°", 51.5, -0.1),
                String.format("%,.1f km", 2.25),
                String.format("%,d", 4994),
                "Next round"),
            List.of(
                "Round 5 of 5",
                "Rue de Rivoli, Paris",
                "No guess",
                "—",
                "0",
                "View final results")),
        reveals);
  }
}
