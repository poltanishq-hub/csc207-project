package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;

/** Publishes the completed round after all of its display fields are ready. */
public final class RoundResultPresenter {
  private final RoundViewModel model;

  /**
   * Connects round outcomes to the reveal model observed by the view.
   *
   * @param model model observed by the round reveal view
   */
  public RoundResultPresenter(RoundViewModel model) {
    this.model = model;
  }

  /**
   * Formats the completed round and publishes one reveal notification.
   *
   * @param result round outcome containing the guess, distance and awarded points
   */
  public void present(RoundResult result) {
    GeoPoint guess = result.getGuess();
    int round = result.getRoundNumber();
    model.setRoundLabel("Round " + round + " of 5");
    model.setTargetName(ChallengeTarget.displayName(result.getLocationId()));
    model.setGuess(
        guess == null
            ? "No guess"
            : String.format("%.3f°, %.3f°", guess.getLatitude(), guess.getLongitude()));
    model.setDistance(guess == null ? "—" : String.format("%,.1f km", result.getDistanceKm()));
    model.setPoints(String.format("%,d", result.getScore()));
    model.setNextButtonText(round == 5 ? "View final results" : "Next round");
    model.fireRoundChanged();
  }
}
