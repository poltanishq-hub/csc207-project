package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.GetDailyResultOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.challenge.GetDailyResultOutputData;
import java.util.ArrayList;
import java.util.List;

/**
 * Presenter for the challenge result screens. Interactor calls the methods below when it is
 * finished. They turn the entities (numbers, dates) into display text and stores it in the
 * ResultViewModel, then tells the view to refresh. Basically, does the output formatting.
 */
public class ChallengePresenter implements GetDailyResultOutputBoundary {
  private final ResultViewModel resultViewModel;

  /**
   * Connects daily result output to the final summary model.
   *
   * @param resultViewModel model observed by the final results screen
   */
  public ChallengePresenter(ResultViewModel resultViewModel) {
    this.resultViewModel = resultViewModel;
  }

  /** Called once the player's result is found. */
  @Override
  public void prepareSuccessView(GetDailyResultOutputData outputData) {
    DailyResult result = outputData.getDailyResult();

    // Builds a display row for each of the five rounds.
    List<ResultViewModel.RoundRow> rows = new ArrayList<>();
    for (RoundResult round : result.getRoundResults()) {
      rows.add(makeRow(round));
    }

    // Fill in View Model with text to be displayed.
    resultViewModel.setTotalScore(String.format("%,d", result.getTotalScore()));
    resultViewModel.setMaxScore("25,000");
    resultViewModel.setDate(result.getChallengeDate().toString());
    resultViewModel.setRows(rows);
    resultViewModel.setSaveFailed(false);
    resultViewModel.setMessage("");
    // Tell View the data has changed.
    resultViewModel.fireResultChanged();
  }

  /** Clears the result fields and presents the lookup error. */
  @Override
  public void prepareFailView(String errorMessage) {
    resultViewModel.setTotalScore("");
    resultViewModel.setDate("");
    resultViewModel.setRows(new ArrayList<>());
    resultViewModel.setMessage(errorMessage);
    resultViewModel.fireResultChanged();
  }

  /** Turns one RoundResult into one row of display text. */
  private ResultViewModel.RoundRow makeRow(RoundResult round) {
    int roundNumber = round.getRoundNumber();

    String targetName = ChallengeTarget.displayName(round.getLocationId());
    String guess =
        round.getGuess() == null
            ? "No guess"
            : String.format(
                "%.2f, %.2f", round.getGuess().getLatitude(), round.getGuess().getLongitude());
    String distance =
        round.getGuess() == null ? "—" : String.format("%,.0f km", round.getDistanceKm());
    String points = String.format("%,d", round.getScore());

    return new ResultViewModel.RoundRow(roundNumber, targetName, guess, distance, points);
  }
}
