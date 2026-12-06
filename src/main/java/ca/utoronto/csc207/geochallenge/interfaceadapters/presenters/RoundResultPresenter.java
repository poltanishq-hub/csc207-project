package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.challenge.FinishRoundOutputData;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.util.Optional;
import java.util.concurrent.Executor;

/** Publishes the completed round after all of its display fields are ready. */
public final class RoundResultPresenter implements DailyGameOutputBoundary {
  private final Executor display;
  private final RoundViewModel model;

  /**
   * Connects round outcomes to the reveal model observed by the view.
   *
   * @param model model observed by the round reveal view
   */
  public RoundResultPresenter(RoundViewModel model, Executor display) {
    this.model = model;
    this.display = display;
  }

  @Override
  public void savedGameChecked(Optional<DailyResult> saved) {
    display.execute(() -> model.gameChecked(saved.orElse(null)));
  }

  @Override
  public void photoLoaded(RoundPhotoSource.Photo photo) {
    display.execute(() -> model.photoLoaded(photo.image, photo.position, photo.credit));
  }

  @Override
  public void gameSaved(DailyResult saved) {
    display.execute(() -> model.gameSaved(saved));
  }

  @Override
  public void lookupFailed() {
    display.execute(
        () ->
            model.reportFailure(
                RoundViewModel.LOOKUP_FAILED,
                "Could not check today's result. Check your connection."));
  }

  @Override
  public void photoFailed(String reason) {
    display.execute(
        () ->
            model.reportFailure(
                RoundViewModel.PHOTO_FAILED,
                reason == null ? RoundViewModel.PHOTO_UNAVAILABLE : reason));
  }

  @Override
  public void saveFailed() {
    display.execute(
        () ->
            model.reportFailure(
                RoundViewModel.SAVE_FAILED,
                "Your score could not be saved. Retry before leaving."));
  }

  @Override
  public void roundFinished(FinishRoundOutputData output) {
    display.execute(() -> present(output));
  }

  private void present(FinishRoundOutputData output) {
    GeoPoint guess = output.guess;
    int round = output.round;
    model.setRoundLabel("Round " + round + " of " + output.totalRounds);
    model.setTargetName(output.targetName);
    model.setGuess(
        guess == null
            ? "No guess"
            : String.format("%.3f°, %.3f°", guess.getLatitude(), guess.getLongitude()));
    model.setDistance(guess == null ? "—" : String.format("%,.1f km", output.distanceKm));
    model.setPoints(String.format("%,d", output.score));
    model.setFinalRound(round == output.totalRounds);
    model.setNextButtonText(model.isFinalRound() ? "View final results" : "Next round");
    model.fireRoundChanged();
  }
}
